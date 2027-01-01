package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.option.ReducedFrames;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.DoublePredicate;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiLanguage;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityTrackerEntry;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MouseHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.client.GuiScrollingList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;
import org.lwjgl.util.vector.Matrix4f;

/** The options for how the view turns and tilts, what is drawn how often and from how far away, and what the wheel does. */
final class VersionViewOptionsGameTest implements ClientGameTest {
	private static final Logger LOGGER = LogManager.getLogger("version-gametest");
	private static final double PRECISION = 0.01;
	private static final int ON = 1;
	private static final int NOTCH = 120;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		// Only then does the mouse turn the view, and the wheel choose an item.
		context.runOnClient(client -> WindowFocus.pretend(client, true));
		try {
			checkTilt(context);
			checkFlashes(context);
			checkEntityDistance(context);
			checkTracking(context);
			checkFrames(context);
			checkMouse(context);
			checkHotbar(context);
			checkList(context);
			checkOtherList(context);
			checkChat(context);
			checkCreative(context);
		} finally {
			context.runOnClient(client -> WindowFocus.pretend(client, false));
			Settings.configure(context, config -> {
				for (NewerOption option : NewerOption.values()) {
					config.setOption(option, option.defaultValue());
				}
			});
		}
		context.leaveWorld();
	}

	private static void set(final ClientGameTestContext context, final NewerOption option, final int value) {
		Settings.configure(context, config -> config.setOption(option, value));
	}

	private static void reset(final ClientGameTestContext context, final NewerOption... options) {
		for (NewerOption option : options) {
			set(context, option, option.defaultValue());
		}
	}

	private static void expect(final String what, final double expected, final double found) {
		LOGGER.info("{}: {}", what, found);
		check(Math.abs(found - expected) < PRECISION, what + " should be " + expected + ", was " + found);
	}

	// The view

	/** By how many degrees being hurt tilts the view when it tilts the most. */
	private static double tilt(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			Method tilt = Internals.method(EntityRenderer.class, "hurtCameraEffect", float.class);
			client.thePlayer.maxHurtTime = 10000;
			// The tilt goes with the sine of the fourth power of the time.
			client.thePlayer.hurtTime = (int) (10000 * Math.pow(0.5, 0.25));
			client.thePlayer.attackedAtYaw = 30.0F;
			Matrix4f matrix = ModelView.of(() -> Internals.call(tilt, client.entityRenderer, 0.0F));
			client.thePlayer.hurtTime = 0;
			client.thePlayer.attackedAtYaw = 0.0F;
			return Math.toDegrees(Math.acos(Math.min((matrix.m00 + matrix.m11 + matrix.m22 - 1.0) / 2.0, 1.0)));
		});
	}

	private static void checkTilt(final ClientGameTestContext context) {
		expect("the tilt without a change", 14.0, tilt(context));
		set(context, NewerOption.DAMAGE_TILT, 50);
		expect("the tilt at 50 %", 7.0, tilt(context));
		set(context, NewerOption.DAMAGE_TILT, 0);
		expect("the tilt at 0 %", 0.0, tilt(context));
		reset(context, NewerOption.DAMAGE_TILT);
	}

	/** Lets lightning strike, and returns how much brighter the sky gets. */
	private static double flash(final ClientGameTestContext context) {
		context.waitFor("the end of the last flash", client -> client.theWorld.getLastLightningBolt() == 0 && client.theWorld.weatherEffects.isEmpty());
		double[] brightness = new double[2];
		brightness[0] = brightness[1] = context.computeOnClient(VersionViewOptionsGameTest::sky);
		context.runOnServer(server -> {
			WorldServer world = GameRuleValues.world(server);
			EntityPlayerMP player = GameRuleValues.player(server);
			world.addWeatherEffect(new EntityLightningBolt(world, player.posX + 20.0, player.posY, player.posZ + 20.0));
		});
		context.waitFor("the lightning", client -> {
			brightness[1] = Math.max(brightness[1], sky(client));
			return !client.theWorld.weatherEffects.isEmpty();
		});
		for (int i = 0; i < 10; i++) {
			context.waitTick();
			brightness[1] = Math.max(brightness[1], context.computeOnClient(VersionViewOptionsGameTest::sky));
		}
		return brightness[1] - brightness[0];
	}

	private static double sky(final Minecraft client) {
		Vec3 color = client.theWorld.getSkyColor(client.thePlayer, 1.0F);
		return color.xCoord;
	}

	private static void checkFlashes(final ClientGameTestContext context) {
		context.runCommand("/time set 18000");
		context.waitFor("the night", client -> sky(client) < 0.05);
		double seen = flash(context);
		set(context, NewerOption.HIDE_SKY_FLASHES, ON);
		double hidden = flash(context);
		LOGGER.info("Lightning makes the sky brighter by {}, and by {} without flashes", seen, hidden);
		check(seen > 0.2, "lightning should light up the sky, but it got brighter by " + seen);
		check(hidden == 0.0, "lightning should not light up the sky with the option, but it got brighter by " + hidden);
		reset(context, NewerOption.HIDE_SKY_FLASHES);
		context.runCommand("/time set 6000");
		// The lightning may have set something alight or not.
		context.runOnServer(server -> GameRuleValues.world(server).loadedEntityList.stream().filter(entity -> !(entity instanceof EntityPlayer)).forEach(Entity::setDead));
	}

	// The distance

	/** The largest distance below 10000 at which {@code isTrue}, which is true up to there. */
	private static double limit(final DoublePredicate isTrue) {
		double from = 0.0;
		double to = 10000.0;
		while (to - from > PRECISION / 10.0) {
			double middle = (from + to) / 2.0;
			if (isTrue.test(middle)) {
				from = middle;
			} else {
				to = middle;
			}
		}
		return from;
	}

	private static double visibleUpTo(final ClientGameTestContext context, final boolean isFrame) {
		return context.computeOnClient(client -> {
			Entity entity = isFrame ? new EntityItemFrame(client.theWorld) : new EntityPig(client.theWorld);
			return limit(distance -> entity.isInRangeToRenderDist(distance * distance));
		});
	}

	private static void checkEntityDistance(final ClientGameTestContext context) {
		for (int percent : new int[] {100, 50, 500}) {
			set(context, NewerOption.ENTITY_DISTANCE, percent);
			expect("the distance to a pig at " + percent + " %", 57.6 * percent / 100.0, visibleUpTo(context, false));
			expect("the distance to an item frame at " + percent + " %", 1024.0 * percent / 100.0, visibleUpTo(context, true));
		}
		reset(context, NewerOption.ENTITY_DISTANCE);
	}

	/** Up to how many blocks away the server tells the player of a pig. */
	private static double trackedUpTo(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			WorldServer world = GameRuleValues.world(server);
			EntityPlayerMP player = GameRuleValues.player(server);
			EntityPig pig = new EntityPig(world);
			pig.setPosition(0.0, player.posY, 0.0);
			EntityTrackerEntry entry = new EntityTrackerEntry(pig, 80, 3, true);
			double x = player.posX;
			double z = player.posZ;
			player.posZ = 0.0;
			double limit = limit(distance -> {
				player.posX = distance;
				return entry.func_180233_c(player);
			});
			player.posX = x;
			player.posZ = z;
			return limit;
		});
	}

	private static void checkTracking(final ClientGameTestContext context) {
		expect("how far the server tells of a pig", 80.0, trackedUpTo(context));
		set(context, NewerOption.ENTITY_DISTANCE, 250);
		expect("how far the server tells of a pig at 250 %", 200.0, trackedUpTo(context));
		reset(context, NewerOption.ENTITY_DISTANCE);
	}

	// Frames

	private static void checkFrames(final ClientGameTestContext context) {
		FakeKeyboard.tap(context, Keyboard.KEY_F12);
		int usual = context.computeOnClient(client -> client.gameSettings.limitFramerate);
		check(usual > 30, "the game should be allowed to draw many frames, but its limit is " + usual);
		String[] expected = {usual + " " + usual + " " + usual + " " + usual, usual + " " + usual + " " + usual + " 10", usual + " 30 10 10"};
		for (int option = 0; option < expected.length; option++) {
			set(context, NewerOption.REDUCED_FRAMES, option);
			String found = context.computeOnClient(client -> {
				String limits = "";
				for (long idle : new long[] {59_000L, 61_000L, 601_000L}) {
					touch(idle);
					limits += client.getLimitFramerate() + " ";
				}
				touch(0L);
				Method limit = Internals.method(ReducedFrames.class, "limit", int.class, boolean.class, long.class);
				return limits + Internals.call(limit, ClientProxy.reducedFrames(), usual, true, Minecraft.getSystemTime());
			});
			LOGGER.info("The limits after 59, 61, and 601 seconds and while minimized with option {}: {}", option, found);
			check(found.equals(expected[option]), "the limits with option " + option + " should be " + expected[option] + ", were " + found);
		}
		// Whatever the player does ends it.
		List<String> without = new ArrayList<>();
		checkInput(context, "a key", without, () -> FakeKeyboard.tap(context, Keyboard.KEY_F12));
		checkInput(context, "the wheel", without, () -> FakeMouse.turnWheel(context, 0, 0, 1));
		context.setScreen(GuiChat::new);
		checkInput(context, "a key in a screen", without, () -> FakeKeyboard.tap(context, Keyboard.KEY_A));
		checkInput(context, "the mouse in a screen", without, () -> FakeMouse.turnWheel(context, 10, 10, 1));
		context.setScreen(() -> null);
		check(without.isEmpty(), without + " should end the lower limit");
		context.runOnClient(client -> client.thePlayer.inventory.currentItem = 0);
		reset(context, NewerOption.REDUCED_FRAMES);
	}

	private static void touch(final long idle) {
		Internals.set(ClientProxy.reducedFrames(), ReducedFrames.class, "lastInput", Minecraft.getSystemTime() - idle);
	}

	private static void checkInput(final ClientGameTestContext context, final String input, final List<String> without, final Runnable action) {
		context.runOnClient(client -> touch(120_000L));
		int before = context.computeOnClient(Minecraft::getLimitFramerate);
		action.run();
		int after = context.computeOnClient(Minecraft::getLimitFramerate);
		if (before != 30 || after <= 30) {
			without.add(input + " (" + before + ", " + after + ")");
		}
	}

	// The mouse

	private static void checkMouse(final ClientGameTestContext context) {
		for (GameVersion version : new GameVersion[] {null, GameVersion.V1_8_9, GameVersion.V26_4_1}) {
			String camera = version == null ? "the usual camera" : "the cinematic camera of " + version.id();
			if (version != null) {
				Settings.choose(context, Features.CINEMATIC_CAMERA, version);
			}
			float[] usual = turn(context, version != null);
			set(context, NewerOption.INVERT_MOUSE_X, ON);
			float[] inverted = turn(context, version != null);
			reset(context, NewerOption.INVERT_MOUSE_X);
			LOGGER.info("The mouse turns {} by {}, and by {} the other way around", camera, Arrays.toString(usual), Arrays.toString(inverted));
			// How far 26.4.1's cinematic camera turns in a frame depends on how long the frame takes.
			check(usual[0] > 0.1F && usual[1] < -0.05F, camera + " should turn right and up, but turned by " + Arrays.toString(usual));
			check(inverted[0] < -0.1F && inverted[1] < -0.05F, camera + " should turn left and up, but turned by " + Arrays.toString(inverted));
		}
		Settings.choose(context, Features.CINEMATIC_CAMERA, GameVersion.VANILLA);
	}

	/** Moves the mouse right and up, and returns how far the view turns to the right and down. */
	private static float[] turn(final ClientGameTestContext context, final boolean isSmooth) {
		// Without the cinematic camera, a tick forgets what it has left to turn.
		context.waitTicks(2);
		return context.computeOnClient(client -> {
			// The screens of the checks before have taken it away.
			WindowFocus.pretend(client, true);
			ScriptedMouse mouse = new ScriptedMouse();
			MouseHelper own = client.mouseHelper;
			client.mouseHelper = mouse;
			// And so does a frame, of which there may not have been one since then.
			client.entityRenderer.updateCameraAndRender(1.0F, System.nanoTime());
			client.gameSettings.smoothCamera = isSmooth;
			client.thePlayer.rotationPitch = 0.0F;
			float yaw = client.thePlayer.rotationYaw;
			client.entityRenderer.updateCameraAndRender(0.5F, System.nanoTime());
			mouse.move(200, 100);
			client.entityRenderer.updateCameraAndRender(1.0F, System.nanoTime());
			client.entityRenderer.updateRenderer();
			client.entityRenderer.updateCameraAndRender(1.0F, System.nanoTime());
			client.gameSettings.smoothCamera = false;
			client.mouseHelper = own;
			float[] turned = {client.thePlayer.rotationYaw - yaw, client.thePlayer.rotationPitch};
			client.thePlayer.rotationPitch = 0.0F;
			return turned;
		});
	}

	// The wheel

	private static void wheel(final ClientGameTestContext context, final boolean isDiscrete, final int hundredths) {
		set(context, NewerOption.DISCRETE_SCROLLING, isDiscrete ? 1 : 0);
		set(context, NewerOption.SCROLL_SENSITIVITY, hundredths);
	}

	private static int slot(final ClientGameTestContext context) {
		return context.computeOnClient(client -> client.thePlayer.inventory.currentItem);
	}

	/** The slots after each of the movements of the wheel towards the player, starting from the first. */
	private static String slots(final ClientGameTestContext context, final int... parts) {
		context.runOnClient(client -> client.thePlayer.inventory.currentItem = 0);
		StringBuilder slots = new StringBuilder();
		for (int part : parts) {
			FakeMouse.turnWheelPartly(context, 0, 0, -part);
			slots.append(slot(context));
		}
		return slots.toString();
	}

	private static void checkSlots(final ClientGameTestContext context, final boolean isDiscrete, final int hundredths, final String expected,
			final int... parts) {
		wheel(context, isDiscrete, hundredths);
		String found = slots(context, parts);
		LOGGER.info("The slots with discrete scrolling {} at {}/100: {}", isDiscrete, hundredths, found);
		check(found.equals(expected), "the slots with discrete scrolling " + isDiscrete + " at " + hundredths + "/100 should be " + expected
				+ ", were " + found);
	}

	private static void checkHotbar(final ClientGameTestContext context) {
		checkSlots(context, true, 100, "1234", NOTCH, 10, 3 * NOTCH, 10);
		checkSlots(context, true, 50, "0112", NOTCH, NOTCH, 10, 10);
		checkSlots(context, false, 100, "0011210", 48, 48, 48, 24, NOTCH, -NOTCH, -NOTCH);
		// One event never moves by more than one slot.
		checkSlots(context, true, 1000, "123", NOTCH, NOTCH, NOTCH);
		reset(context, NewerOption.DISCRETE_SCROLLING, NewerOption.SCROLL_SENSITIVITY);
	}

	private static void checkSteps(final ClientGameTestContext context, final String list, final double usual, final Runnable toTop,
			final DoubleSupplier place) {
		checkSteps(context, list, usual, toTop, parts -> FakeMouse.turnWheelPartly(context, 100, 100, parts), place);
	}

	/** By how much {@code list} scrolls down with each setting, which is {@code usual} in 1.8.9. */
	private static void checkSteps(final ClientGameTestContext context, final String list, final double usual, final Runnable toTop,
			final IntConsumer turn, final DoubleSupplier place) {
		Object[][] settings = {{true, 100, NOTCH, 1.0}, {true, 100, 30, 1.0}, {false, 100, 30, 0.25}, {false, 200, NOTCH, 2.0}, {true, 50, 30, 0.5}};
		for (Object[] setting : settings) {
			wheel(context, (boolean) setting[0], (int) setting[1]);
			toTop.run();
			turn.accept(-(int) setting[2]);
			double found = place.getAsDouble();
			double expected = usual * (double) setting[3];
			LOGGER.info("The wheel moves {} by {} with {}", list, found, Arrays.toString(setting));
			check(Math.abs(found - expected) < PRECISION, "the wheel should move " + list + " by " + expected + " with " + Arrays.toString(setting)
					+ ", but moved it by " + found);
		}
		reset(context, NewerOption.DISCRETE_SCROLLING, NewerOption.SCROLL_SENSITIVITY);
	}

	private static void checkList(final ClientGameTestContext context) {
		context.setScreen(() -> {
			Minecraft client = Minecraft.getMinecraft();
			return new GuiLanguage(null, client.gameSettings, client.getLanguageManager());
		});
		context.waitTicks(2);
		checkSteps(context, "the list of languages", 9.0,
				() -> context.runOnClient(client -> Internals.set(languages(client), GuiSlot.class, "amountScrolled", 0.0F)),
				() -> context.computeOnClient(client -> (double) (float) Internals.get(languages(client), GuiSlot.class, "amountScrolled")));
		context.setScreen(() -> null);
	}

	private static GuiSlot languages(final Minecraft client) {
		return (GuiSlot) Internals.get(client.currentScreen, GuiLanguage.class, "list");
	}

	/** The kind of list that Forge gives to mods, for example that of the mods. */
	private static void checkOtherList(final ClientGameTestContext context) {
		context.setScreen(ListScreen::new);
		context.waitTicks(2);
		checkSteps(context, "Forge's list", 10.0, () -> context.runOnClient(client -> Internals.set(list(client), GuiScrollingList.class, "scrollDistance", 0.0F)),
				parts -> context.runOnClient(client -> {
					FakeMouse.turnWheelNow(parts);
					list(client).drawScreen(100, 100, 1.0F);
				}), () -> context.computeOnClient(client -> (double) (float) Internals.get(list(client), GuiScrollingList.class, "scrollDistance")));
		context.setScreen(() -> null);
	}

	private static GuiScrollingList list(final Minecraft client) {
		return ((ListScreen) client.currentScreen).list;
	}

	private static final class ListScreen extends GuiScreen {
		private GuiScrollingList list;

		@Override
		public void initGui() {
			this.list = new GuiScrollingList(this.mc, this.width, this.height, 0, this.height, 0, 20, this.width, this.height) {
				@Override
				protected int getSize() {
					return 100;
				}

				@Override
				protected void elementClicked(final int index, final boolean doubleClick) {
				}

				@Override
				protected boolean isSelected(final int index) {
					return false;
				}

				@Override
				protected void drawBackground() {
				}

				@Override
				protected void drawSlot(final int slot, final int right, final int top, final int height, final Tessellator tessellator) {
				}
			};
		}
	}

	private static void checkChat(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			for (int i = 0; i < 80; i++) {
				client.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText("line " + i));
			}
		});
		context.setScreen(GuiChat::new);
		Object[][] settings = {{true, 100, NOTCH, 7}, {true, 100, 30, 7}, {false, 100, 60, 3}, {true, 50, 30, 3}, {true, 1000, NOTCH, 7}};
		for (Object[] setting : settings) {
			wheel(context, (boolean) setting[0], (int) setting[1]);
			context.runOnClient(client -> client.ingameGUI.getChatGUI().resetScroll());
			FakeMouse.turnWheelPartly(context, 100, 100, (int) setting[2]);
			int found = context.computeOnClient(client -> (int) Internals.get(client.ingameGUI.getChatGUI(), GuiNewChat.class, "scrollPos"));
			LOGGER.info("The wheel moves the chat by {} lines with {}", found, Arrays.toString(setting));
			check(found == (int) setting[3], "the wheel should move the chat by " + setting[3] + " lines with " + Arrays.toString(setting)
					+ ", but moved it by " + found);
		}
		reset(context, NewerOption.DISCRETE_SCROLLING, NewerOption.SCROLL_SENSITIVITY);
		context.runOnClient(client -> client.ingameGUI.getChatGUI().clearChatMessages());
		context.setScreen(() -> null);
	}

	private static void checkCreative(final ClientGameTestContext context) {
		context.runCommand("gamemode creative @p");
		context.waitFor("creative mode", client -> client.playerController.isInCreativeMode());
		context.setScreen(() -> new GuiContainerCreative(Minecraft.getMinecraft().thePlayer));
		context.waitTicks(2);
		context.runOnClient(client -> {
			Method choose = Internals.method(GuiContainerCreative.class, "setCurrentCreativeTab", CreativeTabs.class);
			Internals.call(choose, client.currentScreen, CreativeTabs.tabBlock);
		});
		context.runOnClient(client -> scroll(client, 0.0F));
		FakeMouse.turnWheel(context, 100, 100, -1);
		double usual = context.computeOnClient(VersionViewOptionsGameTest::scrolled);
		check(usual > 0.01 && usual < 0.3, "the wheel should move the creative inventory, but it did by " + usual);
		checkSteps(context, "the creative inventory", usual, () -> context.runOnClient(client -> scroll(client, 0.0F)),
				() -> context.computeOnClient(VersionViewOptionsGameTest::scrolled));
		context.setScreen(() -> null);
		context.runCommand("gamemode survival @p");
		context.waitFor("survival mode", client -> !client.playerController.isInCreativeMode());
	}

	private static double scrolled(final Minecraft client) {
		return (float) Internals.get(client.currentScreen, GuiContainerCreative.class, "currentScroll");
	}

	private static void scroll(final Minecraft client, final float place) {
		Internals.set(client.currentScreen, GuiContainerCreative.class, "currentScroll", place);
	}
}
