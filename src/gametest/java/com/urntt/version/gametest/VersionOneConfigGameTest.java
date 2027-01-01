package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.compat.oneconfig.OneConfigAccess;
import com.urntt.version.client.config.ConfigMode;
import com.urntt.version.client.config.ConfigScreenAccess;
import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.config.VersionConfig;
import com.urntt.version.client.config.VersionConfigScreen;
import com.urntt.version.client.config.VersionValues;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Category;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.server.ServerRules;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.font.FontRenderContext;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.common.Loader;
import org.lwjgl.input.Keyboard;

/**
 * With OneConfig, checks its page, its file, and that its settings apply in OneConfig mode. Without OneConfig, it only
 * checks that the mode is not offered.
 */
final class VersionOneConfigGameTest implements ClientGameTest {
	/** OneConfig draws an option's name in this font and size, and the list of versions this far to the right of its start. */
	private static final String FONT = "/assets/oneconfig/font/Medium.otf";
	private static final float FONT_SIZE = 14.0F;
	private static final int NAME_WIDTH = 224;
	private static final int FIRST_NAME_X = 105;
	private static final int FIRST_NAME_Y = 61;
	/** OneConfig fades its screen in. */
	private static final int OPEN_TICKS = 20;

	@Override
	public void run(final ClientGameTestContext context) {
		boolean installed = Loader.isModLoaded(OneConfigBridge.MOD_ID);
		LOGGER.info("OneConfig installed: {}", installed);
		check(OneConfigBridge.isAvailable() == installed, "OneConfig mode should be available exactly with OneConfig");
		if (!installed) {
			check(ClientProxy.config().storedMode() == null, "no mode should have been chosen yet");
			return;
		}
		checkUnchosenMode(context);
		context.runOnClient(client -> checkPage());
		Settings.configure(context, config -> config.setMode(ConfigMode.ONECONFIG));
		checkSettingsApply(context);
		checkFile(context);
		checkScreens(context);
		Settings.configure(context, config -> config.setMode(ConfigMode.CUSTOM));
	}

	/** The other tests choose custom mode, so this reads a new file. */
	private static void checkUnchosenMode(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			VersionConfig config = VersionConfig.load(client.mcDataDir.toPath().resolve("version-unchosen.json"));
			check(config.mode() == ConfigMode.ONECONFIG, "until a mode is chosen, OneConfig should manage the mod, but it was "
					+ config.mode());
			VersionValues applied = VersionValues.copyOf(config.effective());
			check(applied.equals(VersionValues.ONECONFIG_DEFAULTS), "OneConfig's settings should start with their defaults, was " + applied);
		});
	}

	/**
	 * The page must have every feature on the tab of its category, with "follow server" right behind those that servers
	 * suggest versions for, and OneConfig's font must have every character and enough room for every name.
	 */
	private static void checkPage() {
		List<String> tabs = OneConfigAccess.tabs();
		LOGGER.info("The OneConfig page has the tabs {}", tabs);
		check(tabs.get(0).equals(OneConfigAccess.text(SettingKeys.ONECONFIG_GENERAL)), "the general tab should come first, was " + tabs);
		Font font = font();
		for (Category category : Category.values()) {
			List<String> found = new ArrayList<>();
			for (List<OneConfigAccess.Option> section : OneConfigAccess.sections(OneConfigAccess.text(category.nameKey()))) {
				for (int index = 0; index < section.size(); index++) {
					OneConfigAccess.Option option = section.get(index);
					boolean follow = option.name().equals(OneConfigAccess.text(SettingKeys.FOLLOW_SERVER));
					check(!follow || index % 2 == 1, "a feature and its \"follow server\" should share a row, but not " + found);
					if (!follow) {
						found.add(option.name());
					}
				}
			}
			List<String> expected = new ArrayList<>();
			for (Feature feature : Features.ALL) {
				if (feature.category() == category) {
					expected.add(OneConfigAccess.text(feature.nameKey()));
					OneConfigAccess.Option next = OneConfigAccess.followServerOf(feature);
					boolean follows = next != null && next.name().equals(OneConfigAccess.text(SettingKeys.FOLLOW_SERVER));
					check(follows == feature.kind().isSuggested(), "exactly the features servers suggest should have a \"follow server\""
							+ " setting, not so for " + feature);
				}
			}
			check(found.size() == expected.size() && found.containsAll(expected), "the tab of " + category + " should have " + expected
					+ ", but has " + found);
			check(tabs.contains(OneConfigAccess.text(category.nameKey())) == !expected.isEmpty(), "only categories with features should"
					+ " have a tab, not so for " + category);
		}
		for (String tab : tabs) {
			checkDrawable(font, tab);
			for (List<OneConfigAccess.Option> section : OneConfigAccess.sections(tab)) {
				for (OneConfigAccess.Option option : section) {
					checkDrawable(font, option.name());
					checkDrawable(font, option.description());
					double width = font.getStringBounds(option.name(), new FontRenderContext(null, true, true)).getWidth();
					check(!option.isDropdown() || width < NAME_WIDTH, "\"" + option.name() + "\" would reach into its list of versions");
				}
			}
		}
	}

	private static void checkDrawable(final Font font, final String text) {
		int missing = font.canDisplayUpTo(text);
		check(missing < 0, "OneConfig's font should have every character of \"" + text + "\", but lacks one at " + missing);
	}

	private static Font font() {
		try (InputStream stream = VersionOneConfigGameTest.class.getResourceAsStream(FONT)) {
			return Font.createFont(Font.TRUETYPE_FONT, stream).deriveFont(FONT_SIZE);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		} catch (FontFormatException e) {
			throw new AssertionError(e);
		}
	}

	/** Changes the page's options as its widgets do, and checks what then applies in a world and to its server. */
	private static void checkSettingsApply(final ClientGameTestContext context) {
		KeyBinding toggleKey = context.bindKey(ClientProxy.TOGGLE_KEY_NAME, Keyboard.KEY_J);
		context.createWorld();
		context.runOnClient(client -> {
			OneConfigAccess.choose(Features.VELOCITY_CUTOFF, GameVersion.V26_4_1);
			OneConfigAccess.choose(Features.MINING_FATIGUE, GameVersion.V1_7_10);
		});
		JumpHeight.check(context, JumpHeight.IN_1_8_9, "while OneConfig's toggle is off");
		context.pressKey(toggleKey);
		check(json(context).get("enabled").getAsBoolean(), "the toggle key should turn on OneConfig's toggle and save it");
		check(ClientProxy.config().enabled(), "the mod's own toggle should stay as it was");
		JumpHeight.check(context, JumpHeight.IN_26_4_1, "with OneConfig's settings");
		expectOnServer(GameVersion.V1_7_10);

		context.runOnClient(client -> OneConfigAccess.flipCardSwitch());
		expectOnServer(GameVersion.VANILLA);
		context.runOnClient(client -> general(SettingKeys.ENABLED).set(true));
		expectOnServer(GameVersion.V1_7_10);

		context.runOnClient(client -> {
			OneConfigAccess.Option follow = OneConfigAccess.followServerOf(Features.MINING_FATIGUE);
			check(follow.get().equals(true), "features should follow the server by default");
			follow.set(false);
			check(!ClientProxy.config().effective().followsServer(Features.MINING_FATIGUE), "the setting should apply");
			follow.set(true);
		});
		checkOptions(context);
		for (GameVersion version : GameVersion.NEWEST_FIRST) {
			context.runOnClient(client -> preset(version).click());
			Choices choices = context.computeOnClient(client -> ClientProxy.config().effective().choices());
			check(choices.equals(Choices.preset(version)), "the button should set every feature to " + version + ", was " + choices);
			context.runOnClient(client -> {
				for (Feature feature : Features.ALL) {
					Object shown = OneConfigAccess.versionOf(feature).get();
					check(shown.equals(feature.versions().indexOf(feature.behaviorOf(version))), "the page should show " + version + " for "
							+ feature + ", but shows " + shown);
				}
			});
		}
		context.runOnClient(client -> preset(GameVersion.VANILLA).click());
		context.unbindKey(toggleKey);
		context.leaveWorld();
	}

	/** Sliders give OneConfig fractions, switches truth values. */
	private static void checkOptions(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			for (NewerOption option : NewerOption.values()) {
				Object expected = option.isSwitch() ? (Object) (option.defaultValue() == option.maximum()) : (Object) option.defaultValue();
				Object shown = OneConfigAccess.optionFor(option).get();
				check(shown.equals(expected), option + " should start with " + expected + ", but does with " + shown);
			}
			OneConfigAccess.optionFor(NewerOption.BIOME_BLEND).set(5.0F);
			OneConfigAccess.optionFor(NewerOption.CONTRAST_OUTLINE).set(true);
			check(NewerOption.BIOME_BLEND.value() == 5 && NewerOption.CONTRAST_OUTLINE.isOn(), "the page's options should apply, but the biomes"
					+ " blend over " + NewerOption.BIOME_BLEND.value() + " blocks");
			check(OneConfigAccess.optionFor(NewerOption.BIOME_BLEND).get().equals(5), "the page should show the option's new value");
		});
		JsonObject saved = json(context).getAsJsonObject("options");
		check(saved.get(NewerOption.BIOME_BLEND.id()).getAsInt() == 5, "the option should be saved, but the file holds " + saved);
		context.runOnClient(client -> {
			OneConfigAccess.optionFor(NewerOption.BIOME_BLEND).set((float) NewerOption.BIOME_BLEND.defaultValue());
			OneConfigAccess.optionFor(NewerOption.CONTRAST_OUTLINE).set(false);
		});
	}

	private static void expectOnServer(final GameVersion expected) {
		GameVersion version = ServerRules.version(Features.MINING_FATIGUE);
		check(version == expected, "the world should follow OneConfig's settings with " + expected + ", was " + version);
	}

	/** Another profile brings its own file, which may come from another version of the mod. */
	private static void checkFile(final ClientGameTestContext context) {
		JsonObject file = json(context);
		for (Feature feature : Features.ALL) {
			check(file.getAsJsonObject("versions").get(feature.id()).getAsString().equals(GameVersion.VANILLA.id()), "the file should"
					+ " have the version of " + feature + ", but holds " + file);
			check(file.getAsJsonObject("followServer").has(feature.id()) == feature.kind().isSuggested(), "the file should tell whether "
					+ feature + " follows the server, but holds " + file);
		}
		context.runOnClient(client -> {
			write("{\"enabled\": false, \"versions\": {\"velocity_cutoff\": \"26.4.1\", \"from_a_newer_release\": \"26.4.1\"}}");
			OneConfigAccess.readFileAgain();
			VersionValues values = VersionValues.copyOf(ClientProxy.config().effective());
			check(!values.enabled() && values.choices().equals(Choices.VANILLA.with(Features.VELOCITY_CUTOFF, GameVersion.V26_4_1))
					&& values.followsServer(Features.MINING_FATIGUE), "the other profile's settings should apply, was " + values);
			OneConfigAccess.choose(Features.VELOCITY_CUTOFF, GameVersion.VANILLA);
		});
		check(json(context).getAsJsonObject("versions").has("from_a_newer_release"), "an unknown feature's version should stay in the file");
	}

	private static void write(final String content) {
		try {
			Files.write(OneConfigAccess.file(), content.getBytes(StandardCharsets.UTF_8));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static JsonObject json(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			try {
				return new JsonParser().parse(new String(Files.readAllBytes(OneConfigAccess.file()), StandardCharsets.UTF_8))
						.getAsJsonObject();
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		});
	}

	/**
	 * The mod's own screen shows OneConfig's settings without letting the player change them, and leads to the page. Only the
	 * device for the sounds is chosen here, because the page's lists cannot change.
	 */
	private static void checkScreens(final ClientGameTestContext context) {
		context.setScreen(() -> new VersionConfigScreen(null));
		context.moveCursor(0, 0);
		Map<String, GuiButton> buttons = context.computeOnClient(client ->
				ConfigScreenAccess.buttons((VersionConfigScreen) client.currentScreen));
		List<String> usable = Arrays.asList(SettingKeys.MODE, SettingKeys.OPEN_ONECONFIG, SettingKeys.NEWER_ASSETS,
				SettingKeys.SOUND_DEVICE);
		for (Map.Entry<String, GuiButton> button : buttons.entrySet()) {
			check(button.getValue().enabled == usable.contains(button.getKey()), "only OneConfig should change its settings, but "
					+ button.getKey() + " was " + (button.getValue().enabled ? "enabled" : "disabled"));
		}
		check(buttons.keySet().containsAll(usable), "the settings should have the buttons " + usable + ", but have " + buttons.keySet());
		check(!buttons.containsKey(SettingKeys.MULTIPLAYER_MODE), "OneConfig mode has no multiplayer rules");
		context.takeScreenshot("version-settings-oneconfig");

		context.runOnClient(client ->
				ConfigScreenAccess.click((VersionConfigScreen) client.currentScreen, SettingKeys.OPEN_ONECONFIG));
		context.waitFor("the mod's page in OneConfig", client -> OneConfigAccess.showsPage(client.currentScreen));
		context.waitTicks(OPEN_TICKS);
		List<String> tabs = context.computeOnClient(client -> OneConfigAccess.tabs());
		for (int index = 0; index < tabs.size(); index++) {
			String tab = tabs.get(index);
			context.runOnClient(client -> OneConfigAccess.openTab(client.currentScreen, tab));
			context.waitTicks(OPEN_TICKS);
			// Over the name of the first feature, so that OneConfig shows what it changes.
			context.moveCursor(FIRST_NAME_X, FIRST_NAME_Y);
			context.waitTicks(OPEN_TICKS);
			context.takeScreenshot("version-oneconfig-page-" + index);
			context.moveCursor(0, 0);
		}
		context.setScreen(() -> null);

		context.runOnClient(client -> general(SettingKeys.TITLE).click());
		context.waitFor("the mod's own screen", client -> client.currentScreen instanceof VersionConfigScreen);
		context.setScreen(() -> null);
	}

	/** The option of the general tab named by {@code nameKey}. */
	private static OneConfigAccess.Option general(final String nameKey) {
		return general(OneConfigAccess.text(nameKey), 0);
	}

	/** The button that applies the preset of {@code version}; all of them have the same name. */
	private static OneConfigAccess.Option preset(final GameVersion version) {
		return general(OneConfigAccess.text(SettingKeys.ONECONFIG_PRESET), GameVersion.NEWEST_FIRST.indexOf(version));
	}

	private static OneConfigAccess.Option general(final String name, final int skipped) {
		int left = skipped;
		for (OneConfigAccess.Option option : OneConfigAccess.sections(OneConfigAccess.text(SettingKeys.ONECONFIG_GENERAL)).get(0)) {
			if (option.name().equals(name) && left-- == 0) {
				return option;
			}
		}
		throw new AssertionError("the general tab has no option " + name);
	}
}
