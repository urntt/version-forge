package com.urntt.version.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Checks what the configuration, the network, and the screen rely on for every feature of the registry. */
class FeaturesTest {
	@Test
	void everyFeatureHasAStableIdAndOffersVanilla() {
		assertTrue(!Features.ALL.isEmpty(), "the registry should not be empty");
		for (Feature feature : Features.ALL) {
			assertTrue(feature.id().matches("[a-z][a-z0-9_]*"), feature + " should have a plain lowercase id");
			assertEquals(Optional.of(feature), Features.byId(feature.id()));
			assertTrue(feature.supports(GameVersion.VANILLA), feature + " should offer vanilla's behavior");
			assertTrue(feature.versions().size() > 1, feature + " should offer another version than vanilla");
			List<GameVersion> sorted = new ArrayList<>(feature.versions());
			Collections.sort(sorted);
			assertEquals(sorted, feature.versions(), feature + " should list its versions in release order");
		}
		assertEquals(Optional.empty(), Features.byId("no_such_feature"));
	}

	@Test
	void versionsAreFoundByIdAndListedNewestFirst() {
		for (GameVersion version : GameVersion.values()) {
			assertEquals(Optional.of(version), GameVersion.byId(version.id()));
		}
		assertEquals(Optional.empty(), GameVersion.byId("1.12.2"));
		assertEquals(GameVersion.values().length, GameVersion.NEWEST_FIRST.size());
		assertEquals(GameVersion.V26_4_1, GameVersion.NEWEST_FIRST.get(0));
	}

	@Test
	void aFeatureFallsBackToVanillaForAVersionItDoesNotOffer() {
		assertEquals(GameVersion.V1_7_10, TestFeatures.SERVER_RULE.behaviorOf(GameVersion.V1_7_10));
		assertEquals(GameVersion.VANILLA, TestFeatures.CLIENT_FEEL.behaviorOf(GameVersion.V1_7_10));
		assertEquals(GameVersion.V26_4_1, TestFeatures.CLIENT_FEEL.behaviorOf(GameVersion.V26_4_1));
	}
}
