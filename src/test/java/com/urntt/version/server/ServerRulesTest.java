package com.urntt.version.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Checks a dedicated server's settings file. */
class ServerRulesTest {
	@TempDir
	Path directory;

	private Path path;

	@BeforeEach
	void setUp() {
		this.path = this.directory.resolve("config").resolve("version-server.json");
	}

	@Test
	void aMissingFileIsCreatedWithEveryFeatureOnVanilla() throws IOException {
		assertEquals(Choices.VANILLA, ServerRules.read(this.path));
		String written = this.content();
		for (Feature feature : Features.ALL) {
			assertTrue(written.contains("\"" + feature.id() + "\": \"" + GameVersion.VANILLA.id() + "\""),
					feature + " should be listed on vanilla's version, but the file was " + written);
		}
	}

	@Test
	void versionsAreReadAndMissingFeaturesAdded() throws IOException {
		this.write("{\"features\": {\"mining_fatigue\": \"1.7.10\", \"no_such_feature\": \"26.4.1\"}}");
		assertEquals(Choices.VANILLA.with(Features.MINING_FATIGUE, GameVersion.V1_7_10), ServerRules.read(this.path));
		assertTrue(this.content().contains(Features.VELOCITY_CUTOFF.id()), "the file should be rewritten with every feature");
	}

	@Test
	void anUnreadableFileFallsBackToVanillaAndIsLeftAlone() throws IOException {
		this.write("{ not json");
		assertEquals(Choices.VANILLA, ServerRules.read(this.path));
		assertEquals("{ not json", this.content());
	}

	@Test
	void anEmptyFileCountsAsVanilla() throws IOException {
		this.write("");
		assertEquals(Choices.VANILLA, ServerRules.read(this.path));
	}

	private void write(final String content) throws IOException {
		Files.createDirectories(this.path.getParent());
		Files.write(this.path, content.getBytes(StandardCharsets.UTF_8));
	}

	private String content() throws IOException {
		return new String(Files.readAllBytes(this.path), StandardCharsets.UTF_8);
	}
}
