package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.mojang.authlib.GameProfile;
import com.urntt.version.VersionMod;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.Scene;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.config.ConfigMode;
import com.urntt.version.client.config.ConfigScreenAccess;
import com.urntt.version.client.config.ServerListScreen;
import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.config.VersionConfig;
import com.urntt.version.client.config.VersionConfigScreen;
import com.urntt.version.client.config.VersionValues;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.server.ServerRules;
import com.urntt.version.text.ServerTexts;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.GameRules;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.client.IModGuiFactory;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import org.lwjgl.input.Keyboard;

/**
 * Checks that Forge loads the mod with its metadata and Mixin all of its mixins, the defaults, the settings screens in
 * both languages, the keys, and that a world follows its host and tells so in the command. The rules of the settings
 * themselves are unit-tested.
 */
final class VersionClientGameTest implements ClientGameTest {
	/** More would cover much of the screen at its smallest size, 320 x 240. */
	private static final int MAX_TOOLTIP_LINES = 10;
	private static final List<String> SCENE_RULE_KEYS = Arrays.asList(SettingKeys.SINGLEPLAYER_DEFAULT,
			SettingKeys.MULTIPLAYER_DEFAULT, SettingKeys.RESET_ON_WORLD_EXIT, SettingKeys.RESET_ON_GAME_EXIT,
			SettingKeys.MULTIPLAYER_MODE, SettingKeys.EDIT_SERVERS);

	@Override
	public void run(final ClientGameTestContext context) {
		checkMetadata();
		checkDefaults(context);
		checkSettingsScreen(context);
		checkServerListScreen(context);
		checkScreensInLanguage(context, "zh_CN");
		checkScreensInLanguage(context, "en_US");

		context.createWorld();
		context.waitFor("the controller to see the world",
				client -> ClientProxy.controller().scene().kind() == Scene.Kind.SINGLEPLAYER);
		JumpHeight.check(context, JumpHeight.IN_1_8_9, "with the defaults");
		context.takeScreenshot("version-world");
		checkKeys(context);
		checkHostedWorld(context);
		checkTextsForClientsWithoutTheMod(context);
		context.leaveWorld();
		context.waitFor("the controller to see the disconnect",
				client -> ClientProxy.controller().scene().kind() == Scene.Kind.NONE);
		checkMixins();
	}

	/** Two mixins for the same class must not add methods with the same name: Mixin leaves one out and only logs that. */
	private static void checkMixins() {
		try {
			for (String line : Files.readAllLines(Paths.get("logs", "latest.log"), StandardCharsets.UTF_8)) {
				check(!line.contains("overwrite conflict"), "every method of the mixins should be there: " + line);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void checkMetadata() {
		ModContainer mod = Loader.instance().getIndexedModList().get(VersionMod.MOD_ID);
		check(mod != null, "Forge should have loaded the mod");
		LOGGER.info("Loaded {} {}: {}", mod.getName(), mod.getVersion(), mod.getMetadata().description);
		check(mod.getVersion().endsWith("+" + Loader.MC_VERSION), "the mod's version should name the Minecraft version, but is "
				+ mod.getVersion());
		check(mod.getVersion().equals(mod.getMetadata().version), "mcmod.info and version.properties should name the same version");
		check(VersionConfigScreen.class.getName().equals(guiFactoryScreen(mod)), "Forge's mod list should open the settings");
	}

	/** The screen Forge's mod list opens for {@code mod}, which it creates from the class the annotation names. */
	private static String guiFactoryScreen(final ModContainer mod) {
		try {
			String factory = mod.getGuiClassName();
			return ((IModGuiFactory) Class.forName(factory).newInstance()).mainConfigGuiClass()
					.getName();
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void checkDefaults(final ClientGameTestContext context) {
		check(VersionConfig.pathIn(Loader.instance().getConfigDir()).toFile().isFile(),
				"the config file should be created on startup");
		VersionValues applied = context.computeOnClient(client -> VersionValues.copyOf(ClientProxy.config().effective()));
		check(applied.equals(VersionValues.DEFAULTS), "the defaults should apply after installing, but were " + applied);
	}

	/** Clicks through the settings screen: the mode, a feature's version, whether it follows the server, and a preset. */
	private static void checkSettingsScreen(final ClientGameTestContext context) {
		context.setScreen(() -> new VersionConfigScreen(null));
		checkEditable(context, true);
		click(context, SettingKeys.MODE);
		if (OneConfigBridge.isAvailable()) {
			check(mode(context) == ConfigMode.ONECONFIG, "the mode button should offer OneConfig mode, was " + mode(context));
			click(context, SettingKeys.MODE);
		}
		check(mode(context) == ConfigMode.DISABLED, "the mode button should select disabled mode, was " + mode(context));
		checkEditable(context, false);
		context.takeScreenshot("version-settings-disabled");
		click(context, SettingKeys.MODE);
		check(mode(context) == ConfigMode.CUSTOM, "the mode button should select custom mode again");
		checkEditable(context, true);

		Feature feature = Features.MINING_FATIGUE;
		click(context, feature.nameKey());
		check(saved().choices().get(feature) == GameVersion.V26_4_1,
				"a feature's button should go from 1.8.9 to the next version and save it");
		String label = context.computeOnClient(client -> buttons().get(feature.nameKey()).displayString);
		check(label.equals(I18n.format(feature.nameKey()) + ": 26.4.1"), "the button should show the version, was " + label);
		click(context, feature.nameKey());
		check(saved().choices().get(feature) == GameVersion.V1_7_10, "the versions should start over after the newest one");

		String follow = SettingKeys.FOLLOW_SERVER + "." + feature.id();
		click(context, follow);
		check(!saved().followsServer(feature), "the follow server button should be saved");
		click(context, follow);

		click(context, SettingKeys.PRESET + "." + GameVersion.V26_4_1.id());
		check(saved().choices().equals(Choices.preset(GameVersion.V26_4_1)), "the preset should set every feature");
		click(context, SettingKeys.PRESET + "." + GameVersion.VANILLA.id());
		check(saved().choices().equals(Choices.VANILLA), "vanilla's preset should set every feature back");
		checkOptions(context);
		context.setScreen(() -> null);
	}

	/** The options 1.8.9 lacks: a switch, a list, and a slider, whose middle a click finds. Presets leave them alone. */
	private static void checkOptions(final ClientGameTestContext context) {
		click(context, NewerOption.SNEAK_TOGGLE.nameKey());
		check(saved().options().get(NewerOption.SNEAK_TOGGLE) == 1, "an option's switch should be saved");
		click(context, NewerOption.BIOME_BLEND.nameKey());
		int blend = saved().options().get(NewerOption.BIOME_BLEND);
		check(blend == 4, "the middle of the slider from 0 to 7 should be 4, but was " + blend);
		String label = context.computeOnClient(client -> buttons().get(NewerOption.BIOME_BLEND.nameKey()).displayString);
		check(label.equals(I18n.format(NewerOption.BIOME_BLEND.nameKey()) + ": 9x9"), "the slider should show how many blocks it mixes, was " + label);
		click(context, NewerOption.FOV_EFFECTS.nameKey());
		label = context.computeOnClient(client -> buttons().get(NewerOption.FOV_EFFECTS.nameKey()).displayString);
		check(label.equals(I18n.format(NewerOption.FOV_EFFECTS.nameKey()) + ": 25%"), "half of 26.4.1's slider should be 25 %, was " + label);
		click(context, NewerOption.DISTORTION.nameKey());
		label = context.computeOnClient(client -> buttons().get(NewerOption.DISTORTION.nameKey()).displayString);
		check(label.equals(I18n.format(NewerOption.DISTORTION.nameKey()) + ": 50%"), "half of the slider should be 50 %, was " + label);
		String window = NewerOption.SPRINT_WINDOW.nameKey();
		for (int value : new int[] {NewerOption.SPRINT_WINDOW.defaultValue(), 0}) {
			Settings.configure(context, config -> config.setOption(NewerOption.SPRINT_WINDOW, value));
			context.setScreen(() -> new VersionConfigScreen(null));
			label = context.computeOnClient(client -> buttons().get(window).displayString);
			check(label.equals(value == 0 ? "Sprint Window: OFF" : "Sprint Window: 7"), "the slider should show " + value + " ticks, was " + label);
		}
		click(context, NewerOption.ATTACK_INDICATOR.nameKey());
		check(saved().options().get(NewerOption.ATTACK_INDICATOR) == 2, "a click should choose the next value of a list");
		label = context.computeOnClient(client -> buttons().get(NewerOption.ATTACK_INDICATOR.nameKey()).displayString);
		check(label.equals("Attack Indicator: Hotbar"), "the button should name the value, was " + label);
		context.takeScreenshot("version-settings-options");
		click(context, SettingKeys.PRESET + "." + GameVersion.VANILLA.id());
		check(saved().options().get(NewerOption.BIOME_BLEND) == blend, "a preset should leave the options alone");
		Settings.configure(context, config -> {
			for (NewerOption option : NewerOption.values()) {
				config.setOption(option, option.defaultValue());
			}
		});
	}

	/** Checks which of the open settings screen's buttons can be pressed. */
	private static void checkEditable(final ClientGameTestContext context, final boolean editable) {
		Map<String, GuiButton> buttons = context.computeOnClient(client -> buttons());
		for (String key : SCENE_RULE_KEYS) {
			check(buttons.containsKey(key), "the settings screen should have a button for " + key);
		}
		for (Feature feature : Features.ALL) {
			check(buttons.containsKey(feature.nameKey()), "the settings screen should have a button for " + feature);
			check(buttons.containsKey(SettingKeys.FOLLOW_SERVER + "." + feature.id()) == feature.kind().isSuggested(),
					"exactly the features servers suggest should have a follow server button, not so for " + feature);
		}
		for (NewerOption option : NewerOption.values()) {
			check(buttons.containsKey(option.nameKey()), "the settings screen should have a button for " + option);
		}
		for (Map.Entry<String, GuiButton> button : buttons.entrySet()) {
			boolean expected = editable || button.getKey().equals(SettingKeys.MODE) || button.getKey().equals(SettingKeys.NEWER_ASSETS);
			check(button.getValue().enabled == expected, button.getKey() + " should be " + (expected ? "enabled" : "disabled"));
		}
	}

	/** Opens the server list from the settings, where only valid addresses can be saved, and Escape saves nothing. */
	private static void checkServerListScreen(final ClientGameTestContext context) {
		context.setScreen(() -> new VersionConfigScreen(null));
		click(context, SettingKeys.EDIT_SERVERS);
		editServers(context, screen -> {
			ConfigScreenAccess.addServer(screen, "mc.example.com:25566");
			ConfigScreenAccess.addServer(screen, "not an address");
			check(ConfigScreenAccess.validity(screen).equals(Arrays.asList(true, false)), "only the first address should be valid");
			ConfigScreenAccess.save(screen);
		});
		check(saved().servers().isEmpty(), "an invalid address should keep the list from being saved");
		editServers(context, ConfigScreenAccess::cancel);
		check(saved().servers().isEmpty(), "Escape should save nothing");

		check(context.computeOnClient(client -> client.currentScreen instanceof VersionConfigScreen),
				"Escape should lead back to the settings");
		click(context, SettingKeys.EDIT_SERVERS);
		editServers(context, screen -> {
			ConfigScreenAccess.addServer(screen, "mc.example.com:25566");
			ConfigScreenAccess.save(screen);
		});
		check(saved().servers().equals(Collections.singletonList("mc.example.com:25566")), "the address should be saved, but the list was "
				+ saved().servers());
		context.setScreen(() -> null);
		Settings.configure(context, config -> config.setServers(Collections.<String>emptyList()));
	}

	/** What a test does on the open server list, whose input handlers may throw. */
	private interface ServerListAction {
		void run(ServerListScreen screen) throws IOException;
	}

	private static void editServers(final ClientGameTestContext context, final ServerListAction action) {
		context.runOnClient(client -> {
			check(client.currentScreen instanceof ServerListScreen, "the server list should be open, but it was " + client.currentScreen);
			try {
				action.run((ServerListScreen) client.currentScreen);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		});
		context.waitTick();
	}

	/** Takes screenshots of both screens and checks that every tooltip is short enough. */
	private static void checkScreensInLanguage(final ClientGameTestContext context, final String language) {
		context.switchLanguage(language);
		check(!context.computeOnClient(client -> I18n.format(SettingKeys.TITLE)).equals(SettingKeys.TITLE),
				"the translation " + language + " should be loaded");
		context.setScreen(() -> new VersionConfigScreen(null));
		context.moveCursor(0, 0);
		context.takeScreenshot("version-settings-" + language);
		int longest = 0;
		for (String name : context.computeOnClient(client -> buttons()).keySet()) {
			List<String> lines = context.computeOnClient(client -> ConfigScreenAccess.tooltipLines(screen(), name));
			check(lines.size() <= MAX_TOOLTIP_LINES, "the tooltip of " + name + " in " + language + " has " + lines.size()
					+ " lines: " + lines);
			longest = Math.max(longest, lines.size());
		}
		LOGGER.info("The longest tooltip in {} has {} lines", language, longest);

		String feature = Features.VELOCITY_CUTOFF.nameKey();
		context.runOnClient(client -> ConfigScreenAccess.scrollTo(screen(), feature));
		context.waitForFrames(2);
		int[] center = context.computeOnClient(client -> {
			GuiButton button = buttons().get(feature);
			return new int[] {button.xPosition + button.width / 2, button.yPosition + button.height / 2};
		});
		context.moveCursor(center[0], center[1]);
		context.takeScreenshot("version-settings-tooltip-" + language);
		context.moveCursor(0, 0);

		Settings.configure(context, config -> config.setServers(Arrays.asList("mc.example.com", "192.168.1.5")));
		context.setScreen(() -> new ServerListScreen(null, ClientProxy.config()));
		context.takeScreenshot("version-server-list-" + language);
		context.setScreen(() -> null);
		Settings.configure(context, config -> config.setServers(Collections.<String>emptyList()));
	}

	/** The keys are unbound at first; the toggle key switches and saves the main toggle, and the other opens the screen. */
	private static void checkKeys(final ClientGameTestContext context) {
		check(context.keyBinding(ClientProxy.TOGGLE_KEY_NAME).getKeyCodeDefault() == Keyboard.KEY_NONE
				&& context.keyBinding(ClientProxy.OPEN_SETTINGS_KEY_NAME).getKeyCodeDefault() == Keyboard.KEY_NONE,
				"the keys should not be bound by default");
		KeyBinding toggleKey = context.bindKey(ClientProxy.TOGGLE_KEY_NAME, Keyboard.KEY_J);
		KeyBinding openSettingsKey = context.bindKey(ClientProxy.OPEN_SETTINGS_KEY_NAME, Keyboard.KEY_K);

		Settings.choose(context, Features.VELOCITY_CUTOFF, GameVersion.V26_4_1);
		context.pressKey(toggleKey);
		check(!saved().enabled(), "the toggle key should turn the mod off and save it");
		context.takeScreenshot("version-toggled-off");
		JumpHeight.check(context, JumpHeight.IN_1_8_9, "while the mod is off");
		context.pressKey(toggleKey);
		check(saved().enabled(), "the toggle key should turn the mod on again");
		JumpHeight.check(context, JumpHeight.IN_26_4_1, "after turning the mod on again");
		Settings.choose(context, Features.VELOCITY_CUTOFF, GameVersion.VANILLA);

		context.pressKey(openSettingsKey);
		check(context.computeOnClient(client -> client.currentScreen instanceof VersionConfigScreen),
				"the settings key should open the settings screen");
		context.setScreen(() -> null);

		Settings.configure(context, config -> config.setMode(ConfigMode.DISABLED));
		context.pressKey(toggleKey);
		check(saved().enabled(), "the toggle key should change nothing in disabled mode");
		context.takeScreenshot("version-toggle-unavailable");
		Settings.configure(context, config -> config.setMode(ConfigMode.CUSTOM));
		context.unbindKey(toggleKey);
		context.unbindKey(openSettingsKey);
	}

	/** An integrated server applies its host's versions, shows them, and refuses to change them with the command. */
	private static void checkHostedWorld(final ClientGameTestContext context) {
		Settings.choose(context, Features.MINING_FATIGUE, GameVersion.V1_7_10);
		check(ServerRules.version(Features.MINING_FATIGUE) == GameVersion.V1_7_10, "the world should follow its host");
		try (ChatRecorder chat = new ChatRecorder()) {
			context.sendChat("/version rules");
			String entry = I18n.format("commands.version.rules.entry", I18n.format(Features.MINING_FATIGUE.nameKey()), "1.7.10");
			context.waitFor("the rules in the chat", client -> chat.contains(entry));
			check(chat.contains(I18n.format("commands.version.rules.header.hosted")), "the rules should name the host, but the chat was "
					+ chat);
			context.runOnClient(client -> chat.clear());
			// The player created the world with cheats off.
			context.sendChat("/version preset 26.4.1");
			context.waitFor("the refusal in the chat", client -> chat.contains(I18n.format("commands.generic.permission")));
			context.runOnClient(client -> chat.clear());
			context.runCommand("version preset 26.4.1");
			context.sendChat("/version");
			context.waitFor("the usage in the chat", client -> chat.contains(I18n.format("commands.version.usage")));
		}
		check(ServerRules.version(Features.MINING_FATIGUE) == GameVersion.V1_7_10, "the command should change nothing here");
		checkCompletions(context);
		checkGameRules(context);
		Settings.choose(context, Features.MINING_FATIGUE, GameVersion.VANILLA);
	}

	/** One command sets all newer game rules to what a version starts with, and leaves 1.8.9's own alone. */
	private static void checkGameRules(final ClientGameTestContext context) {
		for (String version : new String[] {"26.4.1", "1.8.9"}) {
			context.runCommand("version gamerules " + version);
			context.runOnServer(server -> {
				GameRules rules = server.getEntityWorld().getGameRules();
				StringBuilder found = new StringBuilder();
				int differing = 0;
				for (NewerGameRule rule : NewerGameRule.values()) {
					String expected = version.equals("1.8.9") ? rule.defaultValue() : rule.newerDefaultValue();
					check(rules.getString(rule.id()).equals(expected), rule.id() + " should be " + expected + " as in " + version + ", but is "
							+ rules.getString(rule.id()));
					if (!rule.defaultValue().equals(rule.newerDefaultValue())) {
						found.append(' ').append(rule.id()).append('=').append(expected);
						differing++;
					}
				}
				LOGGER.info("The game rules as in {}:{}", version, found);
				check(differing == 6, differing + " rules should start differently");
				check(!rules.getBoolean("doMobSpawning"), "the command should leave 1.8.9's rules alone");
			});
		}
		try (ChatRecorder chat = new ChatRecorder()) {
			context.sendChat("/version gamerules 26.4.1");
			context.waitFor("the refusal in the chat", client -> chat.contains(I18n.format("commands.generic.permission")));
		}
		check(context.computeOnServer(server -> server.getEntityWorld().getGameRules().getString("locatorBar")).equals("false"),
				"players without permission should change no rules");
	}

	/** Everyone can read the rules, so the tab key offers players only that, and operators and the console the rest. */
	private static void checkCompletions(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityPlayerMP host = server.getConfigurationManager().getPlayerList().get(0);
			checkCompletions(server, host, "version ", "rules");
			checkCompletions(server, server, "version ", "rules", "set", "preset", "reload", "gamerules");
			checkCompletions(server, server, "version gamerules ", "1.8.9", "26.4.1");
			checkCompletions(server, server, "version set mining_f", "mining_fatigue");
			checkCompletions(server, server, "version set velocity_cutoff ", "1.8.9", "26.4.1");
			checkCompletions(server, server, "version preset 1.", "1.8.9", "1.7.10");
		});
	}

	private static void checkCompletions(final MinecraftServer server, final ICommandSender sender, final String input,
			final String... expected) {
		List<String> options = server.getCommandManager().getTabCompletionOptions(sender, input, sender.getPosition());
		check(new HashSet<>(options).equals(new HashSet<>(Arrays.asList(expected))), "\"" + input + "\" should offer "
				+ Arrays.toString(expected) + ", but offers " + options);
	}

	/** Only clients that told the server they have the mod receive translations; the others receive text. */
	private static void checkTextsForClientsWithoutTheMod(final ClientGameTestContext context) {
		String key = Features.MINING_FATIGUE.nameKey();
		context.runOnServer(server -> {
			EntityPlayerMP host = server.getConfigurationManager().getPlayerList().get(0);
			check(ServerTexts.translatable(host, key) instanceof ChatComponentTranslation, "the host should receive translations");
			check(ServerTexts.translatable(server, key) instanceof ChatComponentTranslation, "so should the console");

			EntityPlayerMP other = new EntityPlayerMP(server, server.worldServerForDimension(0),
					new GameProfile(UUID.randomUUID(), "vanilla"), host.theItemInWorldManager);
			other.playerNetServerHandler = new NetHandlerPlayServer(server, connected(), other);
			IChatComponent text = ServerTexts.translatable(other, "commands.version.rules.entry",
					ServerTexts.translatable(other, key), "1.7.10");
			check(text instanceof ChatComponentText && text.getUnformattedText().equals("Mining Fatigue: 1.7.10"),
					"a client without Forge should receive the text, but received " + text);
			host.theItemInWorldManager.thisPlayerMP = host;
			check(ServerTexts.translatable(FakePlayerFactory.getMinecraft(server.worldServerForDimension(0)), key)
					instanceof ChatComponentText, "a mod's fake player has no client");
		});
	}

	/** A connection that is open but leads nowhere, as a client without Forge has it. */
	private static NetworkManager connected() {
		NetworkManager connection = new NetworkManager(EnumPacketDirection.SERVERBOUND);
		new EmbeddedChannel(connection);
		return connection;
	}

	private static ConfigMode mode(final ClientGameTestContext context) {
		return context.computeOnClient(client -> ClientProxy.config().mode());
	}

	/** Reads the settings from the file, to see what was saved. */
	private static VersionConfig saved() {
		return VersionConfig.load(VersionConfig.pathIn(Loader.instance().getConfigDir()));
	}

	/** Scrolls to the button {@code name} of the open settings screen and clicks it. */
	private static void click(final ClientGameTestContext context, final String name) {
		context.runOnClient(client -> ConfigScreenAccess.scrollTo(screen(), name));
		context.waitForFrames(2);
		context.runOnClient(client -> ConfigScreenAccess.click(screen(), name));
		context.waitTick();
	}

	private static Map<String, GuiButton> buttons() {
		return ConfigScreenAccess.buttons(screen());
	}

	private static VersionConfigScreen screen() {
		Object screen = Minecraft.getMinecraft().currentScreen;
		check(screen instanceof VersionConfigScreen, "the settings screen should be open, but it was " + screen);
		return (VersionConfigScreen) screen;
	}
}
