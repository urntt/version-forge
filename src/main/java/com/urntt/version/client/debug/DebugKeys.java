package com.urntt.version.client.debug;

import com.google.common.collect.ImmutableSet;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.crash.CrashReport;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ReportedException;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

/**
 * {@link Features#DEBUG_KEYS} and {@link Features#MODE_SWITCHER}: what F3 does together with other keys in 26.4.1 ({@code
 * KeyboardHandler}). With either, F3 alone shows the debug screen when it is released, because until then it can still be
 * part of a combination.
 */
public final class DebugKeys {
	/** How long F3 and C have to be held for a crash, in milliseconds; 1.8.9 only waits for 6000 of them. */
	public static final long CRASH_MILLIS = 10_000L;

	private static final int MODIFIER = Keyboard.KEY_F3;
	/** What does something together with F3 in 1.8.9. */
	private static final Set<Integer> OLDER_COMBINATIONS = ImmutableSet.of(Keyboard.KEY_A, Keyboard.KEY_B, Keyboard.KEY_D,
			Keyboard.KEY_F, Keyboard.KEY_H, Keyboard.KEY_P, Keyboard.KEY_S, Keyboard.KEY_T);
	private static final long COUNTDOWN_STEP_MILLIS = 1_000L;

	private final Minecraft minecraft = Minecraft.getMinecraft();
	private boolean areBordersShown;
	/** What the debug screen showed before the last key. */
	private DebugView shown = new DebugView(this.minecraft.gameSettings);
	/** What it shows once F3 is released, or {@code null} while F3 is not held. */
	private DebugView next;
	private boolean wasCombined;
	/** Since when F3 and C are held, or 0. */
	private long crashKeysTime;
	/** The last time the player was told about the crash. */
	private long crashToldTime;
	private WorldSettings.GameType mode;
	/** The mode the player had before the one they have, or {@code null} if it never changed. */
	private WorldSettings.GameType previousMode;

	public static boolean isNewer(final Feature feature) {
		return VersionRules.client(feature) == GameVersion.V26_4_1;
	}

	/** Fired after the game has handled a key itself, and only while no screen is open. */
	@SubscribeEvent
	public void onKey(final InputEvent.KeyInputEvent event) {
		int key = Keyboard.getEventKey();
		boolean isPressed = Keyboard.getEventKeyState();
		if (key == MODIFIER) {
			if (!isPressed) {
				this.release();
			} else if (isNewer(Features.DEBUG_KEYS) || isNewer(Features.MODE_SWITCHER)) {
				// The game has already shown or hidden the debug screen.
				this.next = new DebugView(this.minecraft.gameSettings);
				this.shown.apply(this.minecraft.gameSettings);
				this.wasCombined = false;
			}
		} else if (isPressed && Keyboard.isKeyDown(MODIFIER)) {
			if (this.combine(key)) {
				this.wasCombined = true;
				this.forgetPress(key);
			} else if (OLDER_COMBINATIONS.contains(key)) {
				this.wasCombined = true;
			}
		}
		this.shown = new DebugView(this.minecraft.gameSettings);
	}

	@SubscribeEvent
	public void onClientTick(final TickEvent.ClientTickEvent event) {
		if (event.phase == TickEvent.Phase.START) {
			this.shown = new DebugView(this.minecraft.gameSettings);
			return;
		}
		if (!Keyboard.isKeyDown(MODIFIER)) {
			// Released in a screen, which keeps its keys to itself.
			this.release();
		}
		this.countDown();
		WorldSettings.GameType current = this.minecraft.theWorld == null ? null : this.minecraft.playerController.getCurrentGameType();
		if (current != this.mode) {
			this.previousMode = current == null ? null : this.mode;
			this.mode = current;
		}
	}

	@SubscribeEvent
	public void onRenderWorldLast(final RenderWorldLastEvent event) {
		if (this.areBordersShown && isNewer(Features.DEBUG_KEYS) && !this.isReduced()) {
			ChunkBorders.draw(this.minecraft.getRenderViewEntity(), event.partialTicks);
		}
	}

	private void release() {
		if (this.next != null && !this.wasCombined) {
			this.next.apply(this.minecraft.gameSettings);
		}
		this.next = null;
	}

	/** Does what a key does together with F3, and returns whether there is anything. */
	private boolean combine(final int key) {
		if (key == Keyboard.KEY_F4 && isNewer(Features.MODE_SWITCHER) && this.minecraft.currentScreen == null) {
			// In 1.8.9, F4 also turns off how a spectated mob sees the world, each time it is pressed.
			this.minecraft.entityRenderer.switchUseShader();
			if (this.mayChangeMode()) {
				this.minecraft.displayGuiScreen(new ModeSwitcherScreen(this, this.previousMode));
			} else {
				this.tell(DebugTexts.NO_MODE_PERMISSION);
			}
			return true;
		}
		if (key == Keyboard.KEY_N && isNewer(Features.MODE_SWITCHER)) {
			this.spectate();
			return true;
		}
		if (key == Keyboard.KEY_Q && isNewer(Features.DEBUG_KEYS)) {
			this.tellHelp();
			return true;
		}
		if (!isNewer(Features.DEBUG_KEYS) || this.isReduced()) {
			return false;
		}
		switch (key) {
			case Keyboard.KEY_G:
				this.areBordersShown = !this.areBordersShown;
				this.tell(this.areBordersShown ? DebugTexts.BORDERS_SHOWN : DebugTexts.BORDERS_HIDDEN);
				return true;
			case Keyboard.KEY_C:
				CopiedCommands.copyLocation(this.minecraft.thePlayer);
				this.tell(DebugTexts.LOCATION_COPIED);
				return true;
			case Keyboard.KEY_I:
				CopiedCommands.copyTarget(this.minecraft, this::tell);
				return true;
			default:
				return false;
		}
	}

	/** Lets the player spectate, or do again what they did before. */
	private void spectate() {
		if (!this.mayChangeMode()) {
			this.tell(DebugTexts.NO_MODE_PERMISSION);
		} else if (this.minecraft.playerController.getCurrentGameType() != WorldSettings.GameType.SPECTATOR) {
			this.changeMode(WorldSettings.GameType.SPECTATOR);
		} else {
			this.changeMode(this.previousMode == null ? WorldSettings.GameType.CREATIVE : this.previousMode);
		}
	}

	/** The server decides whether the player may. */
	void changeMode(final WorldSettings.GameType mode) {
		this.minecraft.thePlayer.sendChatMessage("/gamemode " + mode.getName());
	}

	private void tellHelp() {
		this.tell(DebugTexts.HELP);
		for (DebugHelp line : DebugHelp.values()) {
			if (line.works(this.isReduced())) {
				this.minecraft.ingameGUI.getChatGUI().printChatMessage(new ChatComponentTranslation(line.textKey(), line.keys()));
			}
		}
	}

	/** Only the integrated server says who may use commands; the others just refuse them. */
	private boolean mayChangeMode() {
		MinecraftServer server = this.minecraft.getIntegratedServer();
		return server == null || server.getConfigurationManager().canSendCommands(this.minecraft.thePlayer.getGameProfile());
	}

	/** Keeps a key from also doing what it is bound to. */
	private void forgetPress(final int key) {
		KeyBinding.setKeyBindState(key, false);
		for (KeyBinding binding : this.minecraft.gameSettings.keyBindings) {
			while (binding.getKeyCode() == key && binding.isPressed()) {
				// Each call takes one press back.
			}
		}
	}

	/** Tells how long it takes until the crash that F3 and C cause when they are held, and causes it. */
	private void countDown() {
		if (!isNewer(Features.DEBUG_KEYS) || !Keyboard.isKeyDown(MODIFIER) || !Keyboard.isKeyDown(Keyboard.KEY_C)) {
			this.crashKeysTime = 0L;
			return;
		}
		long time = Minecraft.getSystemTime();
		if (this.crashKeysTime == 0L) {
			this.crashKeysTime = time;
			this.crashToldTime = time;
		}
		long left = CRASH_MILLIS - (time - this.crashKeysTime);
		if (left < 0L) {
			throw new ReportedException(new CrashReport("Manually triggered debug crash", new Throwable()));
		}
		if (time - this.crashToldTime >= COUNTDOWN_STEP_MILLIS) {
			if (this.crashToldTime == this.crashKeysTime) {
				this.tell(DebugTexts.CRASH_ANNOUNCED);
			} else {
				this.tell(EnumChatFormatting.RED, DebugTexts.CRASH_COUNTDOWN,
						MathHelper.ceiling_float_int(left / (float) COUNTDOWN_STEP_MILLIS));
			}
			this.crashToldTime = time;
		}
	}

	private boolean isReduced() {
		return this.minecraft.thePlayer.hasReducedDebug() || this.minecraft.gameSettings.reducedDebugInfo;
	}

	private void tell(final String key) {
		this.tell(EnumChatFormatting.YELLOW, key);
	}

	private void tell(final EnumChatFormatting color, final String key, final Object... values) {
		IChatComponent prefix = new ChatComponentTranslation(DebugTexts.PREFIX);
		prefix.getChatStyle().setColor(color).setBold(true);
		this.minecraft.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText("").appendSibling(prefix).appendText(" ")
				.appendSibling(new ChatComponentTranslation(key, values)));
	}

	/** What the debug screen shows. */
	private static final class DebugView {
		private final boolean isShown;
		private final boolean hasProfiler;
		private final boolean hasLagometer;

		private DebugView(final GameSettings settings) {
			this.isShown = settings.showDebugInfo;
			this.hasProfiler = settings.showDebugProfilerChart;
			this.hasLagometer = settings.showLagometer;
		}

		private void apply(final GameSettings settings) {
			settings.showDebugInfo = this.isShown;
			settings.showDebugProfilerChart = this.hasProfiler;
			settings.showLagometer = this.hasLagometer;
		}
	}
}
