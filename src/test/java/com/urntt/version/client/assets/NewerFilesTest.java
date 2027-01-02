package com.urntt.version.client.assets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.sound.NewerSounds;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gamerule.NewerGameRule;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/** Checks the lists of the newer release's files, and that the mod has something of its own for each. */
class NewerFilesTest {
	/** What players do to blocks with an item. */
	private static final List<String> IN_BLOCKS = Arrays.asList("item.bucket.empty", "item.bucket.empty_lava", "item.crop.plant", "item.nether_wart.plant",
			"item.bone_meal.use", "entity.armor_stand.place");
	private static final List<String> NEUTRAL = Arrays.asList("item.bottle.fill", "entity.mooshroom.", "entity.fishing_bobber.", "entity.ender_eye.",
			"entity.item_frame.", "entity.painting.", "entity.armor_stand.", "entity.squid.", "entity.snow_golem.");

	private final NewerFiles files = NewerFiles.load();

	@Test
	void theFilesAreThoseOfTheNewestVersion() {
		assertEquals(GameVersion.NEWEST_FIRST.get(0).id(), this.files.minecraftVersion());
	}

	/** {@code updateNewerAssets} has to run again after a change to {@code features.json}. */
	@Test
	void theFilesAreExactlyThoseTheFeaturesOptionsAndGameRulesUse() {
		Set<NewerFile> needed = new HashSet<>();
		for (String user : this.files.users()) {
			assertTrue(Features.byId(user).isPresent() || NewerOption.byId(user) != null || user.equals(NewerGameRule.LOCATOR_BAR.id()),
					"nothing is called " + user);
			for (NewerFile file : this.files.neededBy(user)) {
				assertNotNull(file, user + " uses a file that files.json lacks");
				needed.add(file);
			}
		}
		assertEquals(needed, new HashSet<>(this.files.all()));
	}

	@Test
	void everyFileHasAPlace() {
		for (NewerFile file : this.files.all()) {
			assertTrue(file.object().matches("[0-9a-f]{2}/[0-9a-f]{40}") && file.size() > 0, file.path());
			assertEquals(file.path().endsWith(".png"), file.isInJar(), file.path());
			assertTrue(!file.isInJar() || file.offset() > 0 && file.compressed() > 0, file.path());
		}
	}

	/** What plays while the newer sounds are missing. Those that take the place of 1.8.9's need nothing, as 1.8.9's play then. */
	@Test
	void everySoundEventHasSoundsOfVanilla() throws IOException, IllegalAccessException {
		JsonObject own = read("sounds.json");
		List<String> replacing = Arrays.asList(Features.SOUNDS.id(), Features.BLOCK_SOUNDS.id());
		Set<String> needed = events(user -> !replacing.contains(user));
		Set<String> replacements = events(replacing::contains);
		for (Map.Entry<String, JsonElement> event : own.entrySet()) {
			JsonObject sounds = event.getValue().getAsJsonObject();
			if (!needed.contains(event.getKey())) {
				// 1.8.9 plays nothing there, although its code tries to. The newer release has a slider for each kind of mob.
				assertTrue(replacements.contains(event.getKey()) && sounds.getAsJsonArray("sounds").size() == 0, event.getKey());
				assertTrue(Arrays.asList("player", "hostile", "neutral").contains(sounds.get("category").getAsString()), event.getKey());
				continue;
			}
			assertEquals(category(event.getKey()), sounds.get("category").getAsString(), event.getKey());
			assertTrue(sounds.getAsJsonArray("sounds").size() > 0, event.getKey());
			for (JsonElement sound : sounds.getAsJsonArray("sounds")) {
				assertTrue(sound.getAsJsonObject().get("name").getAsString().startsWith("minecraft:"), event.getKey());
			}
			needed.remove(event.getKey());
		}
		assertEquals(Collections.emptySet(), needed, "these need sounds of 1.8.9 for as long as the newer ones are missing");
		for (Field field : NewerSounds.class.getFields()) {
			assertTrue(own.has((String) field.get(null)), field.getName());
		}
	}

	/** Which slider changes the volume of {@code event}. Most are of the player, such as the sound of getting into a column of bubbles. */
	private static String category(final String event) {
		if (event.startsWith("ui.toast.")) {
			return "master";
		}
		if (event.startsWith("ambient.")) {
			return "ambient";
		}
		if (event.startsWith("entity.witch.") || event.equals("block.end_portal.spawn")) {
			return "hostile";
		}
		if (event.startsWith("block.") && !event.endsWith("_inside") || IN_BLOCKS.contains(event)) {
			return "block";
		}
		return event.startsWith("item.lead.") || NEUTRAL.stream().anyMatch(event::startsWith) ? "neutral" : "player";
	}

	/** The sound events that the features which {@code users} takes play. Some have the same files. */
	private static Set<String> events(final Predicate<String> users) throws IOException {
		Set<String> events = new TreeSet<>();
		for (Map.Entry<String, JsonElement> user : read("newer_assets/features.json").entrySet()) {
			JsonElement sounds = user.getValue().getAsJsonObject().get("sounds");
			if (sounds != null && users.test(user.getKey())) {
				sounds.getAsJsonArray().forEach(event -> events.add(event.getAsString()));
			}
		}
		return events;
	}

	private static JsonObject read(final String name) throws IOException {
		try (Reader reader = new InputStreamReader(NewerFilesTest.class.getResourceAsStream("/assets/version/" + name), StandardCharsets.UTF_8)) {
			return new JsonParser().parse(reader).getAsJsonObject();
		}
	}

	/** Songs and languages are too large to get them all at once. */
	@Test
	void songsAndLanguagesComeLater() {
		assertEquals(new HashSet<>(Arrays.asList(Features.MUSIC.id(), Features.NAMES.id(), "music_toast")), this.files.later().keySet());
		Set<NewerFile> later = new HashSet<>();
		this.files.later().values().forEach(later::addAll);
		for (NewerFile file : later) {
			assertTrue(file.object().matches("[0-9a-f]{2}/[0-9a-f]{40}") && file.size() > 0, file.path());
			assertEquals(file.path().equals("lang/en_us.json"), file.isInJar(), file.path());
			assertFalse(this.files.all().contains(file), file.path());
		}
		assertEquals(73, this.files.later().get(Features.NAMES.id()).size());
		assertEquals(59, this.files.later().get(Features.MUSIC.id()).size());
	}

	/** What 1.8.9 has itself keeps its texture without the files. */
	@Test
	void everyOtherTextureHasADrawingOfTheMod() {
		List<String> ownTextures = Arrays.asList(Features.BLOCK_ITEM_TEXTURES.id(), Features.MOB_TEXTURES.id(), Features.SCREEN_TEXTURES.id());
		Set<NewerFile> textures = new HashSet<>();
		for (String user : this.files.users()) {
			if (!ownTextures.contains(user)) {
				textures.addAll(this.files.neededBy(user));
			}
		}
		for (NewerFile file : textures) {
			assertTrue(!file.isInJar() || NewerFilesTest.class.getResource("/assets/version/" + file.path()) != null, file.path());
		}
	}
}
