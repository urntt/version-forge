package com.urntt.version.client.assets;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** Checks the lists of the newer release's files, and that the mod has something of its own for each. */
class NewerFilesTest {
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

	@Test
	void everySoundEventHasSoundsOfVanilla() throws IOException, IllegalAccessException {
		JsonObject own;
		try (Reader reader = new InputStreamReader(NewerFilesTest.class.getResourceAsStream("/assets/version/sounds.json"),
				StandardCharsets.UTF_8)) {
			own = new JsonParser().parse(reader).getAsJsonObject();
		}
		Set<String> events = new TreeSet<>();
		for (Map.Entry<String, JsonElement> event : own.entrySet()) {
			events.add(event.getKey());
			assertEquals(event.getKey().startsWith("ui.toast.") ? "master" : "player", event.getValue().getAsJsonObject().get("category").getAsString());
			for (JsonElement sound : event.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
				assertTrue(sound.getAsJsonObject().get("name").getAsString().startsWith("minecraft:"), event.getKey());
			}
		}
		assertEquals(new TreeSet<>(this.files.soundEvents().keySet()), events);
		for (Field field : NewerSounds.class.getFields()) {
			assertTrue(events.contains(field.get(null)), field.getName());
		}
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
