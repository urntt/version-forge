package com.urntt.version.client.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.option.TextBackground;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Mouse;

/**
 * Keeps back the messages of players so that they do not come faster than the player wants, as in 26.4.1 ({@code
 * ChatListener}). A line below the chat tells how many are waiting, and shows the next one when it is clicked.
 */
public final class DelayedChat {
	/** Tells how many messages wait. */
	public static final String WAITING_KEY = "chat.version.waiting";
	private static final long MILLIS_PER_TENTH = 100L;
	private static final int HEIGHT = 9;
	private static final int LEFT = 3;
	/** Where 1.8.9's lowest line ends above the end of the screen, and how much higher 26.4.1's does. */
	private static final int BOTTOM = 27;
	private static final int RISE = 12;
	private static final int PADDING = 4;
	private static final int TEXT = 0xFFFFFF;
	private static final int OPAQUE = 255;
	private static final int ALPHA_SHIFT = 24;

	private final Minecraft minecraft = Minecraft.getMinecraft();
	private final Deque<IChatComponent> waiting = new ArrayDeque<>();
	private long lastMessage;

	/** Shows the message of a player now or later. */
	public void add(final IChatComponent message) {
		if (NewerOption.CHAT_DELAY.value() > 0) {
			this.waiting.add(message);
		} else {
			this.show(message);
		}
	}

	private void show(final IChatComponent message) {
		this.chat().printChatMessage(message);
		this.lastMessage = Minecraft.getSystemTime();
	}

	private GuiNewChat chat() {
		return this.minecraft.ingameGUI.getChatGUI();
	}

	/** How many messages the player has not seen yet. */
	public int count() {
		return this.waiting.size();
	}

	/** Forgets what the player has not seen, who has left the world or wants an empty chat. */
	public void clear() {
		this.waiting.clear();
		this.lastMessage = 0L;
	}

	@SubscribeEvent
	public void onTick(final TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END || this.waiting.isEmpty() || this.minecraft.isGamePaused()) {
			return;
		}
		if (this.minecraft.theWorld == null) {
			this.clear();
			return;
		}
		long delay = NewerOption.CHAT_DELAY.value() * MILLIS_PER_TENTH;
		if (delay == 0L) {
			while (!this.waiting.isEmpty()) {
				this.show(this.waiting.remove());
			}
		} else if (Minecraft.getSystemTime() >= this.lastMessage + delay) {
			this.show(this.waiting.remove());
		}
	}

	/** Draws the line below the chat, whose lowest line ends at 0. */
	public void draw(final int width, final float opacity) {
		if (this.waiting.isEmpty()) {
			return;
		}
		Gui.drawRect(0, 0, width + PADDING, HEIGHT, TextBackground.ofChat(OPAQUE / 2 << ALPHA_SHIFT));
		GlStateManager.enableBlend();
		this.minecraft.fontRendererObj.drawStringWithShadow(this.text(), 0.0F, 1.0F, (int) (OPAQUE * opacity / 2.0F) << ALPHA_SHIFT | TEXT);
		GlStateManager.disableAlpha();
		GlStateManager.disableBlend();
	}

	private String text() {
		return I18n.format(WAITING_KEY, this.waiting.size());
	}

	@SubscribeEvent
	public void onClick(final GuiScreenEvent.MouseInputEvent.Pre event) {
		if (event.gui instanceof GuiChat && !this.waiting.isEmpty() && Mouse.getEventButton() == 0 && Mouse.getEventButtonState()
				&& this.isOver(Mouse.getEventX(), Mouse.getEventY())) {
			this.show(this.waiting.remove());
			event.setCanceled(true);
		}
	}

	/** Whether the text of the line is at a pixel of the window, counted from below. */
	private boolean isOver(final int mouseX, final int mouseY) {
		int pixels = new ScaledResolution(this.minecraft).getScaleFactor();
		float scale = this.chat().getChatScale();
		int bottom = VersionRules.client(Features.CHAT_POSITION) == GameVersion.V26_4_1 ? BOTTOM + RISE : BOTTOM;
		int x = MathHelper.floor_float((mouseX / pixels - LEFT) / scale);
		int y = MathHelper.floor_float((mouseY / pixels - bottom) / scale);
		return x >= 0 && x <= this.minecraft.fontRendererObj.getStringWidth(this.text()) && y < 0 && y >= -HEIGHT;
	}
}
