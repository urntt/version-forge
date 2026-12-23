package com.urntt.version.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Checks how versions are chosen, stored by id, and read back. */
class ChoicesTest {
	@Test
	void presetsSetEveryFeatureToHowTheVersionBehaved() {
		for (GameVersion version : GameVersion.values()) {
			Choices preset = Choices.preset(version);
			for (Feature feature : Features.ALL) {
				assertEquals(feature.behaviorOf(version), preset.get(feature), feature + " in the preset " + version.id());
			}
		}
		assertEquals(Choices.VANILLA, Choices.preset(GameVersion.VANILLA), "vanilla's preset should change nothing");
	}

	@Test
	void unsupportedVersionsAreLeftOut() {
		Choices choices = Choices.VANILLA.with(Features.VELOCITY_CUTOFF, GameVersion.V1_7_10);
		assertSame(Choices.VANILLA, choices, "a version the feature does not offer should count as vanilla");
		Choices changed = Choices.VANILLA.with(Features.VELOCITY_CUTOFF, GameVersion.V26_4_1);
		assertEquals(GameVersion.V26_4_1, changed.get(Features.VELOCITY_CUTOFF));
		assertEquals(Choices.VANILLA, changed.with(Features.VELOCITY_CUTOFF, GameVersion.VANILLA));
	}

	@Test
	void idsListEveryFeatureAndReadBack() {
		Choices choices = Choices.preset(GameVersion.V26_4_1);
		List<String> ids = new ArrayList<>();
		for (Feature feature : Features.ALL) {
			ids.add(feature.id());
		}
		assertEquals(ids, new ArrayList<>(choices.toIds().keySet()), "the ids should follow the registry");
		assertEquals(choices, Choices.fromIds(choices.toIds()));
	}

	@Test
	void unknownIdsAreIgnored() {
		Map<String, String> ids = new LinkedHashMap<>();
		ids.put("no_such_feature", "26.4.1");
		ids.put(Features.VELOCITY_CUTOFF.id(), "1.12.2");
		ids.put(Features.MINING_FATIGUE.id(), "1.7.10");
		Map<Feature, GameVersion> expected = new HashMap<>();
		expected.put(Features.MINING_FATIGUE, GameVersion.V1_7_10);
		assertEquals(Choices.of(expected), Choices.fromIds(ids));
	}
}
