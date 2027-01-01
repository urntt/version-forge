package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.GameKey;
import com.urntt.version.client.debug.DebugKeys;
import com.urntt.version.client.debug.ModeSwitcherScreen;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.client.hud.KeyBindingAccessor;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.GuiControls;
import net.minecraft.client.gui.GuiKeyBindingList;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.GuiSpectator;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.world.WorldSettings;
import org.lwjgl.input.Keyboard;

/** Checks that each key that 1.8.9 does not let the player choose can be chosen, and then does what it did on its usual one. */
final class VersionKeysGameTest implements ClientGameTest {
	private static final int NOTHING = Keyboard.KEY_NONE;
	private static final int OTHER_COMBINATION = Keyboard.KEY_GRAVE;
	private static final int MIDDLE_BUTTON = -98;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		try {
			checkTable(context);
			for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
				Settings.choose(context, Features.DEBUG_KEYS, version);
				checkUsualKeys(context, "with the debug keys of " + version.id());
				chooseOthers(context);
				checkOtherKeys(context, "with the debug keys of " + version.id());
				checkOff(context);
				reset(context);
			}
			checkHelp(context);
			Settings.choose(context, Features.DEBUG_KEYS, GameVersion.VANILLA);
			checkCrash(context);
			checkModes(context);
			checkSpectator(context);
			checkControls(context);
			checkSaving(context);
		} finally {
			reset(context);
			context.runOnClient(client -> client.gameSettings.saveOptions());
			for (int key : new int[] {Keyboard.KEY_F3, OTHER_COMBINATION}) {
				FakeKeyboard.release(context, key);
			}
			Settings.choose(context, Features.DEBUG_KEYS, GameVersion.VANILLA);
			Settings.choose(context, Features.MODE_SWITCHER, GameVersion.VANILLA);
		}
		context.leaveWorld();
	}

	private static KeyBinding binding(final GameKey key) {
		return (KeyBinding) Internals.get(key, GameKey.class, "binding");
	}

	private static void choose(final ClientGameTestContext context, final GameKey key, final int code) {
		context.runOnClient(client -> {
			client.gameSettings.setOptionKeyBinding(binding(key), code);
			KeyBinding.resetKeyBindingArrayAndHash();
		});
	}

	private static void reset(final ClientGameTestContext context) {
		for (GameKey key : GameKey.values()) {
			choose(context, key, binding(key).getKeyCodeDefault());
		}
	}

	/** Vanilla's table only has one binding for each key, so these may not be in it. */
	private static void checkTable(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			for (GameKey key : GameKey.values()) {
				check(!KeyBindingAccessor.version$all().contains(binding(key)), key + " should not take its key from others");
				check(Arrays.asList(client.gameSettings.keyBindings).contains(binding(key)), key + " should be in the controls");
			}
		});
	}

	/** What the keys can change, one word for each. */
	private static String state(final Minecraft client) {
		return "gui=" + client.gameSettings.hideGUI + " shader=" + Internals.get(client.entityRenderer, EntityRenderer.class, "useShader")
				+ " debug=" + client.gameSettings.showDebugInfo + " chart=" + client.gameSettings.showDebugProfilerChart
				+ " boxes=" + client.getRenderManager().isDebugBoundingBox() + " tooltips=" + client.gameSettings.advancedItemTooltips
				+ " pause=" + client.gameSettings.pauseOnLostFocus + " distance=" + client.gameSettings.renderDistanceChunks
				+ " chunks=" + System.identityHashCode(Internals.get(client.renderGlobal, RenderGlobal.class, "viewFrustum"))
				+ " chat=" + ((List<?>) Internals.get(client.ingameGUI.getChatGUI(), GuiNewChat.class, "chatLines")).isEmpty();
	}

	/** Taps {@code key} while {@code held} is held, and returns what changes. */
	private static String effect(final ClientGameTestContext context, final int held, final int key) {
		String[] before = context.computeOnClient(VersionKeysGameTest::state).split(" ");
		if (held != NOTHING) {
			FakeKeyboard.press(context, held);
		}
		FakeKeyboard.tap(context, key);
		if (held != NOTHING) {
			FakeKeyboard.release(context, held);
		}
		String[] after = context.computeOnClient(VersionKeysGameTest::state).split(" ");
		List<String> changed = new ArrayList<>();
		for (int i = 0; i < before.length; i++) {
			if (!before[i].equals(after[i])) {
				changed.add(before[i].substring(0, before[i].indexOf('=')));
			}
		}
		return String.join(" ", changed);
	}

	private static void expect(final ClientGameTestContext context, final String when, final int held, final int key, final String expected) {
		String found = effect(context, held, key);
		String keys = (held == NOTHING ? "" : Keyboard.getKeyName(held) + " + ") + Keyboard.getKeyName(key);
		LOGGER.info("{} changes '{}' {}", keys, found, when);
		check(found.equals(expected), keys + " should change '" + expected + "' " + when + ", but changes '" + found + "'");
	}

	private static void checkUsualKeys(final ClientGameTestContext context, final String when) {
		// Both versions show and hide the debug screen with F3 alone, and leave it as it was after a combination, in 1.8.9 only with another F3.
		boolean isNewer = context.computeOnClient(client -> DebugKeys.isNewer(Features.DEBUG_KEYS));
		expect(context, when, NOTHING, Keyboard.KEY_F1, "gui");
		expect(context, when, NOTHING, Keyboard.KEY_F1, "gui");
		expect(context, when, NOTHING, Keyboard.KEY_F4, "shader");
		expect(context, when, NOTHING, Keyboard.KEY_F3, "debug");
		expect(context, when, NOTHING, Keyboard.KEY_F3, "debug");
		String debug = isNewer ? "" : "debug ";
		expect(context, when, Keyboard.KEY_F3, Keyboard.KEY_B, debug + "boxes");
		expect(context, when, Keyboard.KEY_F3, Keyboard.KEY_H, debug + "tooltips");
		expect(context, when, Keyboard.KEY_F3, Keyboard.KEY_P, debug + "pause");
		expect(context, when, Keyboard.KEY_F3, Keyboard.KEY_A, debug + "chunks");
		expect(context, when, NOTHING, Keyboard.KEY_B, "");
		expect(context, when, NOTHING, Keyboard.KEY_H, "");
	}

	private static void chooseOthers(final ClientGameTestContext context) {
		choose(context, GameKey.TOGGLE_GUI, Keyboard.KEY_J);
		choose(context, GameKey.TOGGLE_SHADER, Keyboard.KEY_K);
		choose(context, GameKey.COMBINATION, OTHER_COMBINATION);
		choose(context, GameKey.DEBUG_SCREEN, Keyboard.KEY_F6);
		// These two change places.
		choose(context, GameKey.HITBOXES, Keyboard.KEY_A);
		choose(context, GameKey.RELOAD_CHUNKS, Keyboard.KEY_B);
		choose(context, GameKey.ADVANCED_TOOLTIPS, Keyboard.KEY_U);
		choose(context, GameKey.PAUSE, Keyboard.KEY_J);
		choose(context, GameKey.RENDER_DISTANCE, Keyboard.KEY_F1);
		choose(context, GameKey.CLEAR_CHAT, NOTHING);
	}

	private static void checkOtherKeys(final ClientGameTestContext context, final String situation) {
		String when = "after the choice of others " + situation;
		expect(context, when, NOTHING, Keyboard.KEY_J, "gui");
		expect(context, when, NOTHING, Keyboard.KEY_J, "gui");
		expect(context, when, NOTHING, Keyboard.KEY_F1, "");
		expect(context, when, NOTHING, Keyboard.KEY_K, "shader");
		expect(context, when, NOTHING, Keyboard.KEY_F4, "");
		expect(context, when, NOTHING, Keyboard.KEY_F6, "debug");
		expect(context, when, NOTHING, Keyboard.KEY_F6, "debug");
		expect(context, when, NOTHING, Keyboard.KEY_F3, "");
		expect(context, when, NOTHING, OTHER_COMBINATION, "");
		expect(context, when, OTHER_COMBINATION, Keyboard.KEY_A, "boxes");
		expect(context, when, OTHER_COMBINATION, Keyboard.KEY_B, "chunks");
		expect(context, when, OTHER_COMBINATION, Keyboard.KEY_U, "tooltips");
		expect(context, when, OTHER_COMBINATION, Keyboard.KEY_H, "");
		// The same key does something else without the one for combinations.
		expect(context, when, OTHER_COMBINATION, Keyboard.KEY_J, "pause");
		expect(context, when, OTHER_COMBINATION, Keyboard.KEY_F1, "distance");
		context.runOnClient(client -> client.gameSettings.renderDistanceChunks--);
		expect(context, when, OTHER_COMBINATION, Keyboard.KEY_D, "");
		expect(context, when, Keyboard.KEY_F3, Keyboard.KEY_A, "");
		expect(context, when, Keyboard.KEY_F3, Keyboard.KEY_U, "");
	}

	private static void checkOff(final ClientGameTestContext context) {
		Settings.configure(context, config -> config.setEnabled(false));
		String when = "while the mod is off";
		expect(context, when, NOTHING, Keyboard.KEY_F1, "gui");
		expect(context, when, NOTHING, Keyboard.KEY_F1, "gui");
		expect(context, when, NOTHING, Keyboard.KEY_J, "");
		expect(context, when, NOTHING, Keyboard.KEY_F6, "");
		expect(context, when, Keyboard.KEY_F3, Keyboard.KEY_B, "debug boxes");
		expect(context, when, Keyboard.KEY_F3, Keyboard.KEY_H, "debug tooltips");
		expect(context, when, OTHER_COMBINATION, Keyboard.KEY_B, "");
		Settings.configure(context, config -> config.setEnabled(true));
	}

	private static List<String> chat(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			List<String> lines = ((List<?>) Internals.get(client.ingameGUI.getChatGUI(), GuiNewChat.class, "chatLines")).stream()
					.map(line -> ((ChatLine) line).getChatComponent().getUnformattedText()).collect(Collectors.toList());
			Collections.reverse(lines);
			return lines;
		});
	}

	private static void checkHelp(final ClientGameTestContext context) {
		chooseOthers(context);
		choose(context, GameKey.HELP, Keyboard.KEY_Y);
		context.runOnClient(client -> client.ingameGUI.getChatGUI().clearChatMessages());
		effect(context, OTHER_COMBINATION, Keyboard.KEY_Y);
		String keys = chat(context).stream().filter(line -> line.contains(" = ")).map(line -> line.substring(0, line.indexOf(" = "))).collect(Collectors.joining(", "));
		LOGGER.info("The list of the keys has {}", keys);
		check(keys.startsWith("GRAVE + B, GRAVE + A, GRAVE + C, GRAVE + NONE, GRAVE + F1, GRAVE + G, GRAVE + U, GRAVE + I, GRAVE + J, GRAVE + Y, "),
				"the list should have the chosen keys, but has " + keys);
		reset(context);
	}

	private static void checkCrash(final ClientGameTestContext context) {
		choose(context, GameKey.COMBINATION, OTHER_COMBINATION);
		choose(context, GameKey.CRASH, Keyboard.KEY_X);
		for (int[] keys : new int[][] {{Keyboard.KEY_F3, Keyboard.KEY_C, 0}, {OTHER_COMBINATION, Keyboard.KEY_C, 0}, {OTHER_COMBINATION, Keyboard.KEY_X, 1}}) {
			FakeKeyboard.press(context, keys[0]);
			FakeKeyboard.press(context, keys[1]);
			boolean isCounting = context.computeOnClient(client -> (long) Internals.get(client, Minecraft.class, "debugCrashKeyPressTime") > 0L);
			FakeKeyboard.release(context, keys[1]);
			FakeKeyboard.release(context, keys[0]);
			FakeKeyboard.tap(context, Keyboard.KEY_F12);
			check(isCounting == (keys[2] == 1), Keyboard.getKeyName(keys[0]) + " and " + Keyboard.getKeyName(keys[1]) + " should " + (keys[2] == 1 ? "" : "not ")
					+ "crash the game when held");
			check(context.computeOnClient(client -> (long) Internals.get(client, Minecraft.class, "debugCrashKeyPressTime") <= 0L), "letting go should stop that");
		}
		reset(context);
	}

	private static void allowCommands(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			server.getConfigurationManager().setCommandsAllowedForAll(true);
			server.worldServers[0].getWorldInfo().setAllowCommands(true);
		});
	}

	private static void waitForMode(final ClientGameTestContext context, final WorldSettings.GameType mode) {
		context.waitFor(mode.getName() + " mode", client -> client.playerController.getCurrentGameType() == mode);
	}

	private static void checkModes(final ClientGameTestContext context) {
		allowCommands(context);
		Settings.choose(context, Features.MODE_SWITCHER, GameVersion.V26_4_1);
		choose(context, GameKey.COMBINATION, OTHER_COMBINATION);
		choose(context, GameKey.SWITCH_MODE, Keyboard.KEY_M);
		choose(context, GameKey.SPECTATE, Keyboard.KEY_U);
		FakeKeyboard.press(context, OTHER_COMBINATION);
		FakeKeyboard.tap(context, Keyboard.KEY_F4);
		check(context.computeOnClient(client -> client.currentScreen == null), "F4 should not open the game mode switcher");
		FakeKeyboard.tap(context, Keyboard.KEY_M);
		String hint = context.computeOnClient(client -> client.currentScreen instanceof ModeSwitcherScreen
				? DrawnTexts.of(() -> client.currentScreen.drawScreen(0, 0, 1.0F)).get(1).text : "no screen");
		check(hint.equals("[ M ] Next"), "M should open the game mode switcher, and choose the next one: " + hint);
		// The one after creative mode, which it starts with.
		FakeKeyboard.tap(context, Keyboard.KEY_M);
		FakeKeyboard.tap(context, Keyboard.KEY_M);
		FakeKeyboard.release(context, OTHER_COMBINATION);
		waitForMode(context, WorldSettings.GameType.ADVENTURE);
		effect(context, OTHER_COMBINATION, Keyboard.KEY_U);
		waitForMode(context, WorldSettings.GameType.SPECTATOR);
		Settings.choose(context, Features.MODE_SWITCHER, GameVersion.VANILLA);
		reset(context);
	}

	/** The player spectates now. */
	private static void checkSpectator(final ClientGameTestContext context) {
		for (int[] keys : new int[][] {{MIDDLE_BUTTON, 2, Keyboard.KEY_V}, {Keyboard.KEY_V, Keyboard.KEY_V, 2}, {-97, 3, 2}}) {
			choose(context, GameKey.SPECTATOR_MENU, keys[0]);
			String opened = "";
			for (int index : new int[] {2, 1}) {
				context.runOnClient(client -> Internals.set(client.ingameGUI.getSpectatorGui(), GuiSpectator.class, "field_175271_i", null));
				context.runOnClient(client -> WindowFocus.pretend(client, true));
				if (keys[index] < 10) {
					FakeMouse.tap(context, keys[index]);
				} else {
					FakeKeyboard.tap(context, keys[index]);
				}
				opened += context.computeOnClient(client -> Internals.get(client.ingameGUI.getSpectatorGui(), GuiSpectator.class, "field_175271_i") != null) + " ";
			}
			check(opened.equals("false true "), "the menu of spectators on " + keys[0] + " should only open with its key, but with another and it: " + opened);
		}
		context.runOnClient(client -> WindowFocus.pretend(client, false));
		choose(context, GameKey.SPECTATOR_MENU, MIDDLE_BUTTON);
		context.runCommand("gamemode survival @p");
		waitForMode(context, WorldSettings.GameType.SURVIVAL);
	}

	/** The names of the keys that the controls show in red. */
	private static List<String> conflicts(final ClientGameTestContext context) {
		context.setScreen(() -> new GuiControls(null, Minecraft.getMinecraft().gameSettings));
		context.waitForFrames(1);
		List<String> conflicts = context.computeOnClient(client -> {
			GuiKeyBindingList list = (GuiKeyBindingList) Internals.get(client.currentScreen, GuiControls.class, "keyBindingList");
			List<String> red = new ArrayList<>();
			int size = (int) Internals.call(Internals.method(GuiKeyBindingList.class, "getSize"), list);
			for (int i = 0; i < size; i++) {
				int index = i;
				List<DrawnTexts.DrawnText> texts = DrawnTexts.of(() -> list.getListEntry(index).drawEntry(index, 0, 0, 200, 20, 0, 0, false));
				if (texts.stream().anyMatch(text -> text.formatted.startsWith("\u00a7c"))) {
					red.add(texts.get(0).text);
				}
			}
			return red;
		});
		return conflicts;
	}

	private static void checkControls(final ClientGameTestContext context) {
		List<String> usual = conflicts(context);
		context.runOnClient(client -> {
			GuiKeyBindingList list = (GuiKeyBindingList) Internals.get(client.currentScreen, GuiControls.class, "keyBindingList");
			list.scrollBy(10_000);
		});
		context.waitForFrames(2);
		context.tryTakeScreenshot("version-controls");
		choose(context, GameKey.HITBOXES, Keyboard.KEY_A);
		List<String> combined = conflicts(context);
		choose(context, GameKey.HITBOXES, Keyboard.KEY_E);
		List<String> without = conflicts(context);
		choose(context, GameKey.HITBOXES, Keyboard.KEY_B);
		choose(context, GameKey.TOGGLE_GUI, Keyboard.KEY_E);
		List<String> alone = conflicts(context);
		choose(context, GameKey.TOGGLE_GUI, Keyboard.KEY_F1);
		context.setScreen(() -> null);
		LOGGER.info("The controls warn of {}, with the hitboxes on A of {}, on E of {}, and with the interface on E of {}", usual, combined, without, alone);
		check(usual.isEmpty() && without.isEmpty(), "the controls should not warn of keys that do not get in each other's way, but of " + usual + " and " + without);
		check(combined.toString().equals("[Reload Chunks, Hitboxes]") || combined.toString().equals("[Hitboxes, Reload Chunks]"),
				"the controls should warn of two combinations with the same key, but of " + combined);
		check(alone.size() == 2 && alone.contains("Hide Interface"), "the controls should warn of two keys that are the same, but of " + alone);
	}

	private static void checkSaving(final ClientGameTestContext context) {
		choose(context, GameKey.HITBOXES, Keyboard.KEY_J);
		context.runOnClient(client -> {
			client.gameSettings.saveOptions();
			try {
				String options = new String(Files.readAllBytes(client.mcDataDir.toPath().resolve("options.txt")), StandardCharsets.UTF_8);
				check(options.contains("key_key.version.hitboxes:" + Keyboard.KEY_J), "the chosen key should be saved");
			} catch (IOException e) {
				throw new AssertionError(e);
			}
			binding(GameKey.HITBOXES).setKeyCode(Keyboard.KEY_B);
			client.gameSettings.loadOptions();
			check(binding(GameKey.HITBOXES).getKeyCode() == Keyboard.KEY_J, "the chosen key should be loaded");
		});
	}
}
