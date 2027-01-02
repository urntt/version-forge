package com.urntt.version;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.version.advancement.Frame;
import com.urntt.version.client.ClientEventHandler;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.GameKey;
import com.urntt.version.client.config.ConfigMode;
import com.urntt.version.client.config.MultiplayerMode;
import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.creative.CreativeCategory;
import com.urntt.version.client.debug.DebugHelp;
import com.urntt.version.client.debug.DebugTexts;
import com.urntt.version.client.hud.DelayedChat;
import com.urntt.version.client.hud.SavedHotbars;
import com.urntt.version.client.hud.SavingIndicator;
import com.urntt.version.client.hud.TooltipTexts;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.sound.Subtitles;
import com.urntt.version.feature.Category;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.feature.Kind;
import com.urntt.version.text.ServerTexts;
import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Checks that both translations hold exactly the keys the mod uses, with the same values filled in. */
class TranslationsTest {
	private static final String LANG_DIRECTORY = "/assets/" + VersionMod.MOD_ID + "/lang/";
	private static final String GLYPH_WIDTHS = "/assets/minecraft/font/glyph_sizes.bin";
	private static final Pattern PLACEHOLDER = Pattern.compile("%(?:(\\d+)\\$)?(.)");
	/** The command writes its keys out where it uses them. */
	private static final Path SOURCES = Paths.get("src/main/java");
	private static final Pattern WRITTEN_KEY = Pattern.compile("\"((?:key|message|screen|config|commands|item|potion)\\.version\\.[A-Za-z0-9_.]*[a-z0-9_])\"");
	/** Each newer command has a key for how to write it. */
	private static final Pattern NEWER_COMMAND = Pattern.compile("super\\(Features\\.[A-Z_]+, \"([a-z]+)\", [A-Z0-9_]+\\);");
	private static final Path ADVANCEMENTS = Paths.get("src/main/resources/assets/version/advancements.json");
	private static final Pattern TRANSLATION = Pattern.compile("\"translate\": \"([^\"]+)\"");
	private static final List<String> COMMAND_KEYS = Arrays.asList("usage", "rules.header", "rules.header.hosted",
			"rules.entry", "set.success", "set.unchanged", "set.unknown_feature", "set.unsupported", "preset.success",
			"preset.unchanged", "preset.unknown", "gamerules.success", "gamerules.unchanged", "gamerules.unknown", "reload.changed", "reload.unchanged", "hosted",
			"locate.usage", "locate.invalid", "locate.not_found", "locate.success", "locate.teleport", "tick.usage",
			"tick.invalid_unit", "tick.query.percentiles", "tick.query.rate", "tick.query.rate.reference",
			"tick.query.time", "tick.query.time.sprinting", "tick.rate.success", "tick.sprint.report",
			"tick.sprint.stop.fail", "tick.sprint.stop.success", "tick.status.frozen", "tick.status.lagging",
			"tick.status.running", "tick.status.sprinting", "tick.step.fail", "tick.step.stop.fail",
			"tick.step.stop.success", "tick.step.success", "advancement.usage", "advancement.unknown", "advancement.unknown_criterion",
			"advancement.nobody", "advancement.without_mod", "reload.usage");
	/** The screen about the newer sounds and textures does the same. */
	private static final List<String> NEWER_ASSETS_KEYS = Arrays.asList("later", "title", "question", "otherwise", "download", "retry",
			"decline", "progress", "failed", "complete");
	/** The game builds the keys of enchantments and status effects from their names. */
	private static final List<String> ENCHANTMENTS = Arrays.asList("mending", "sweeping_edge", "frost_walker", "soul_speed",
			"swift_sneak", "binding_curse", "vanishing_curse");
	private static final List<String> EFFECTS = Arrays.asList("glowing", "levitation", "slow_falling");

	@Test
	void bothLanguagesHoldExactlyTheUsedKeys() throws IOException {
		TreeSet<String> used = usedKeys();
		assertEquals(used, new TreeSet<>(load("en_US").keySet()), "en_US.lang should hold exactly the keys in use");
		assertEquals(used, new TreeSet<>(load("zh_CN").keySet()), "zh_CN.lang should hold exactly the keys in use");
	}

	@Test
	void bothLanguagesFillInTheSameValues() throws IOException {
		Map<String, String> chinese = load("zh_CN");
		for (Map.Entry<String, String> english : load("en_US").entrySet()) {
			assertEquals(placeholders(english.getValue()), placeholders(chinese.get(english.getKey())), english.getKey());
		}
	}

	/**
	 * 1.8.9 reads the width of a glyph from one signed byte, so one that starts in the right half of its cell, such as the
	 * fullwidth left parenthesis, moves the rest of the line far off the screen.
	 */
	@Test
	void everyCharacterHasAWidth() throws IOException {
		byte[] widths = new byte[Character.MAX_VALUE + 1];
		try (DataInputStream stream = new DataInputStream(TranslationsTest.class.getResourceAsStream(GLYPH_WIDTHS))) {
			stream.readFully(widths);
		}
		for (String language : new String[] {"en_US", "zh_CN"}) {
			for (Map.Entry<String, String> entry : load(language).entrySet()) {
				for (char character : entry.getValue().toCharArray()) {
					assertTrue(widths[character] > 0 || character == ' ',
							language + ": " + entry.getKey() + " uses \"" + character + "\", which the game cannot show");
				}
			}
		}
	}

	/** Which values {@code text} fills in; the languages may do so in another order. */
	private static List<String> placeholders(final String text) {
		List<String> placeholders = new ArrayList<>();
		Matcher matcher = PLACEHOLDER.matcher(text);
		int next = 1;
		while (matcher.find()) {
			boolean isPercent = matcher.group(2).equals("%");
			String place = isPercent ? "" : matcher.group(1) == null ? Integer.toString(next++) : matcher.group(1);
			placeholders.add(place + matcher.group(2));
		}
		Collections.sort(placeholders);
		return placeholders;
	}

	/** The keys the code refers to, directly or through the registry, the enums, and the settings' descriptions. */
	private static TreeSet<String> usedKeys() throws IOException {
		TreeSet<String> keys = new TreeSet<>(Arrays.asList(ClientProxy.KEY_CATEGORY, ClientProxy.TOGGLE_KEY_NAME,
				ClientProxy.OPEN_SETTINGS_KEY_NAME, ClientEventHandler.LIMITED_MESSAGE_KEY,
				ClientEventHandler.UNAVAILABLE_MESSAGE_KEY, SavedHotbars.SAVE_KEY_NAME, SavedHotbars.LOAD_KEY_NAME,
				SavedHotbars.SAVED_MESSAGE_KEY, SavingIndicator.TEXT_KEY, DelayedChat.WAITING_KEY));
		for (GameKey key : GameKey.values()) {
			keys.add(key.nameKey());
		}
		keys.add(GameKey.DEBUG_CATEGORY);
		keys.addAll(constants(SettingKeys.class));
		keys.remove(SettingKeys.DESCRIPTION);
		keys.addAll(constants(ServerTexts.class));
		keys.addAll(constants(TooltipTexts.class));
		keys.addAll(constants(DebugTexts.class));
		for (String sound : Subtitles.names().values()) {
			keys.add(Subtitles.KEY_PREFIX + sound);
		}
		keys.add(Subtitles.KEY_PREFIX + Subtitles.HIT);
		// Settings whose tooltip is their own description.
		for (String key : Arrays.asList(SettingKeys.PRESET, SettingKeys.ENABLED, SettingKeys.FOLLOW_SERVER,
				SettingKeys.SINGLEPLAYER_DEFAULT, SettingKeys.MULTIPLAYER_DEFAULT, SettingKeys.RESET_ON_WORLD_EXIT,
				SettingKeys.RESET_ON_GAME_EXIT, SettingKeys.EDIT_SERVERS, SettingKeys.NEWER_ASSETS,
				SettingKeys.SOUND_DEVICE, SettingKeys.OPEN_ONECONFIG, SettingKeys.ONECONFIG_PRESET)) {
			keys.add(key + SettingKeys.DESCRIPTION);
		}
		for (ConfigMode mode : ConfigMode.values()) {
			keys.addAll(Arrays.asList(mode.labelKey(), mode.descriptionKey()));
		}
		for (MultiplayerMode mode : MultiplayerMode.values()) {
			keys.addAll(Arrays.asList(mode.labelKey(), mode.descriptionKey()));
		}
		for (Category category : Category.values()) {
			keys.add(category.nameKey());
		}
		for (Kind kind : Kind.values()) {
			keys.add(kind.descriptionKey());
		}
		for (Feature feature : Features.ALL) {
			keys.addAll(Arrays.asList(feature.nameKey(), feature.descriptionKey()));
			for (GameVersion version : feature.versions()) {
				keys.add(feature.behaviorKey(version));
			}
		}
		for (CreativeCategory category : CreativeCategory.values()) {
			keys.add("itemGroup.version." + category.id());
		}
		for (NewerOption option : NewerOption.values()) {
			keys.addAll(Arrays.asList(option.nameKey(), option.descriptionKey()));
			keys.addAll(option.valueKeys());
		}
		for (DebugHelp line : DebugHelp.values()) {
			keys.add(line.textKey());
		}
		for (String key : COMMAND_KEYS) {
			keys.add("commands.version." + key);
		}
		for (String action : new String[] {"grant", "revoke"}) {
			for (String what : new String[] {".one", ".many", ".criterion"}) {
				for (String who : new String[] {".to_one", ".to_many"}) {
					String key = "commands.version.advancement." + action + what + who;
					keys.addAll(Arrays.asList(key, key + ".failure"));
				}
			}
		}
		for (String key : new String[] {"give.failed", "give.success.multiple", "give.success.single", "take.failed", "take.success.multiple",
				"take.success.single", "unknown"}) {
			keys.add("commands.version.recipe." + key);
		}
		keys.addAll(Arrays.asList("toast.version.recipes", "toast.version.recipes.where"));
		for (Frame frame : Frame.values()) {
			keys.addAll(Arrays.asList("advancements.toast." + frame.id(), "chat.type.advancement." + frame.id()));
		}
		keys.addAll(Arrays.asList("gui.advancements", "advancements.empty", "advancements.sad_label", "advancements.progress"));
		keys.addAll(advancementKeys());
		for (String key : NEWER_ASSETS_KEYS) {
			keys.add("screen.version.newer_assets." + key);
		}
		keys.add("screen.version.recipe_book");
		for (String key : new String[] {"all", "craftable", "more", "next", "page", "previous", "search", "tab.all", "tab.building",
				"tab.equipment", "tab.misc", "tab.redstone"}) {
			keys.add("screen.version.recipe_book." + key);
		}
		for (String name : ENCHANTMENTS) {
			keys.add("enchantment.version." + name);
		}
		for (String name : EFFECTS) {
			keys.add("effect.version." + name);
		}
		keys.addAll(writtenKeys());
		return keys;
	}

	/** What the advancements that come with the mod are called. */
	private static List<String> advancementKeys() throws IOException {
		List<String> keys = new ArrayList<>();
		String file = new String(Files.readAllBytes(ADVANCEMENTS), StandardCharsets.UTF_8);
		Matcher matcher = TRANSLATION.matcher(file);
		while (matcher.find()) {
			keys.add(matcher.group(1));
		}
		assertFalse(keys.isEmpty(), "the advancements should have names");
		return keys;
	}

	/** The keys of the mod's own texts that are written out in its sources; what only starts one ends with a dot there. */
	private static TreeSet<String> writtenKeys() throws IOException {
		TreeSet<String> keys = new TreeSet<>();
		try (Stream<Path> files = Files.walk(SOURCES)) {
			for (Path file : files.filter(path -> path.toString().endsWith(".java")).collect(Collectors.toList())) {
				Matcher matcher = WRITTEN_KEY.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
				while (matcher.find()) {
					keys.add(matcher.group(1));
				}
				Matcher command = NEWER_COMMAND.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
				while (command.find()) {
					keys.add("commands.version." + command.group(1) + ".usage");
				}
			}
		}
		assertTrue(keys.contains(ClientProxy.TOGGLE_KEY_NAME), "the sources should be in " + SOURCES.toAbsolutePath());
		return keys;
	}

	/** The values of the public text constants of {@code type}. */
	private static List<String> constants(final Class<?> type) {
		List<String> values = new ArrayList<>();
		for (Field field : type.getFields()) {
			if (Modifier.isStatic(field.getModifiers()) && field.getType() == String.class) {
				try {
					values.add((String) field.get(null));
				} catch (IllegalAccessException e) {
					throw new AssertionError(e);
				}
			}
		}
		return values;
	}

	/** Reads a 1.8.9 {@code .lang} file: one {@code key=value} per line. */
	static Map<String, String> load(final String language) throws IOException {
		Map<String, String> entries = new LinkedHashMap<>();
		try (InputStream stream = TranslationsTest.class.getResourceAsStream(LANG_DIRECTORY + language + ".lang")) {
			assertNotNull(stream, language + ".lang should exist");
			BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
			String line;
			while ((line = reader.readLine()) != null) {
				if (!line.isEmpty() && !line.startsWith("#")) {
					String[] parts = line.split("=", 2);
					assertEquals(2, parts.length, "every line should be key=value: " + line);
					assertNull(entries.put(parts[0], parts[1]), "duplicate key " + parts[0]);
				}
			}
		}
		return entries;
	}
}
