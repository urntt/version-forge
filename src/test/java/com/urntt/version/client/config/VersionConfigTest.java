package com.urntt.version.client.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.option.OptionValues;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Checks the mod's own settings and their file. */
class VersionConfigTest {
	@TempDir
	Path directory;

	private Path path;

	@BeforeEach
	void setUp() {
		this.path = this.directory.resolve("version.json");
	}

	@Test
	void aMissingFileIsCreatedWithDefaults() throws IOException {
		VersionConfig config = VersionConfig.load(this.path);
		assertEquals(VersionValues.DEFAULTS, VersionValues.copyOf(config));
		assertEquals(Choices.VANILLA, config.choices(), "every feature should behave like vanilla by default");
		assertEquals(ConfigMode.CUSTOM, config.mode());
		for (Feature feature : Features.ALL) {
			assertTrue(this.content().contains("\"" + feature.id() + "\""), "the file should list " + feature);
		}
	}

	@Test
	void settingsAreSavedImmediately() throws IOException {
		VersionConfig config = VersionConfig.load(this.path);
		config.setMode(ConfigMode.DISABLED);
		config.setEnabled(false);
		config.setVersion(Features.VELOCITY_CUTOFF, GameVersion.V26_4_1);
		config.setFollowServer(Features.MINING_FATIGUE, false);
		config.setOption(NewerOption.BIOME_BLEND, 9);
		config.setOption(NewerOption.SNEAK_TOGGLE, 1);
		config.setSingleplayerDefault(false);
		config.setMultiplayerDefault(false);
		config.setResetOnWorldExit(true);
		config.setResetOnGameExit(true);
		config.setMultiplayerMode(MultiplayerMode.BLACKLIST);
		config.setServers(Arrays.asList("mc.example.com", "192.168.1.5"));

		VersionConfig reloaded = VersionConfig.load(this.path);
		assertEquals(ConfigMode.DISABLED, reloaded.mode());
		assertEquals(new VersionValues(false, new SceneRules(false, false, true, true, MultiplayerMode.BLACKLIST,
				Arrays.asList("mc.example.com", "192.168.1.5")),
				Choices.VANILLA.with(Features.VELOCITY_CUTOFF, GameVersion.V26_4_1),
				OptionValues.DEFAULTS.with(NewerOption.BIOME_BLEND, 7).with(NewerOption.SNEAK_TOGGLE, 1),
				Collections.singleton(Features.MINING_FATIGUE)), VersionValues.copyOf(reloaded));
		assertTrue(this.content().contains("\"blacklist\""), "modes should be saved by their lowercase names");
	}

	@Test
	void aPresetSetsEveryFeature() {
		VersionConfig config = VersionConfig.load(this.path);
		for (GameVersion version : GameVersion.values()) {
			config.applyPreset(version);
			assertEquals(Choices.preset(version), config.choices());
			assertEquals(Choices.preset(version), VersionConfig.load(this.path).choices());
		}
	}

	@Test
	void unknownNamesFallBackAndUnknownFeaturesAreKept() throws IOException {
		this.write("{\"mode\": \"bogus\", \"multiplayerMode\": \"bogus\", \"servers\": [\" a.example.com \", \"\", null],"
				+ " \"features\": {\"velocity_cutoff\": {\"version\": \"1.12.2\", \"followServer\": false},"
				+ " \"from_a_newer_release\": {\"version\": \"26.4.1\"}, \"mining_fatigue\": null},"
				+ " \"options\": {\"fov_effects\": -5, \"distortion\": null, \"another_new_one\": 3}}");
		VersionConfig config = VersionConfig.load(this.path);
		assertEquals(ConfigMode.CUSTOM, config.mode());
		assertEquals(MultiplayerMode.DISABLED, config.multiplayerMode());
		assertEquals(Collections.singletonList("a.example.com"), config.servers());
		assertEquals(Choices.VANILLA, config.choices(), "an unknown version should count as vanilla");
		assertFalse(config.followsServer(Features.VELOCITY_CUTOFF));
		assertTrue(config.followsServer(Features.MINING_FATIGUE), "a missing setting should have its default");
		assertTrue(this.content().contains("from_a_newer_release"), "an unknown feature's setting should stay in the file");
		assertEquals(OptionValues.DEFAULTS.with(NewerOption.FOV_EFFECTS, 0), config.options(), "values out of range should count as the nearest");
		assertTrue(this.content().contains("another_new_one"), "an unknown option's value should stay in the file");
	}

	@Test
	void anUnreadableFileFallsBackToDefaultsAndIsLeftAlone() throws IOException {
		this.write("{ not json");
		assertEquals(VersionValues.DEFAULTS, VersionValues.copyOf(VersionConfig.load(this.path)));
		assertEquals("{ not json", this.content());
	}

	@Test
	void disabledModeAppliesVanillaAndEditsNothing() {
		VersionConfig config = VersionConfig.load(this.path);
		config.setVersion(Features.VELOCITY_CUTOFF, GameVersion.V26_4_1);
		assertSame(config, config.effective());
		assertEquals(Optional.of(config), config.editable());

		config.setMode(ConfigMode.DISABLED);
		assertEquals(VersionValues.DISABLED, VersionValues.copyOf(config.effective()));
		assertFalse(config.editable().isPresent(), "nothing should be editable in disabled mode");
		assertEquals(GameVersion.V26_4_1, config.choices().get(Features.VELOCITY_CUTOFF), "the settings should be kept");
	}

	@Test
	void everyChangeIsReported() {
		VersionConfig config = VersionConfig.load(this.path);
		AtomicInteger changes = new AtomicInteger();
		config.setChangeListener(changes::incrementAndGet);
		config.setVersion(Features.VELOCITY_CUTOFF, GameVersion.V26_4_1);
		config.setEnabled(false);
		assertEquals(2, changes.get());
	}

	/** Every frame asks for them many times, so they are only built when a setting changes. */
	@Test
	void choicesAndSceneRulesAreKeptUntilASettingChanges() {
		VersionConfig config = VersionConfig.load(this.path);
		config.setVersion(Features.VELOCITY_CUTOFF, GameVersion.V26_4_1);
		assertSame(config.choices(), config.choices());
		assertSame(config.sceneRules(), config.sceneRules());
		config.setMultiplayerMode(MultiplayerMode.WHITELIST);
		assertEquals(MultiplayerMode.WHITELIST, config.sceneRules().multiplayerMode());
	}

	private void write(final String content) throws IOException {
		Files.write(this.path, content.getBytes(StandardCharsets.UTF_8));
	}

	private String content() throws IOException {
		return new String(Files.readAllBytes(this.path), StandardCharsets.UTF_8);
	}
}
