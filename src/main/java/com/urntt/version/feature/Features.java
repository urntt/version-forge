package com.urntt.version.feature;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The registry of every feature, in the order the settings screen lists them. It is the only place that lists them:
 * the configuration, the settings screen, the network sync, the command, and the tests all read it. {@code
 * docs/behavior.md} records how each one behaves in each version and where that behavior lives in the game's code. The
 * ids are those of urntt/version, so that both mods understand each other's suggestions.
 */
public final class Features {
	/**
	 * When a small velocity counts as zero: each axis below 0.005 in 1.8.9, a horizontal speed below 0.003 now. It sets
	 * the highest jump (1.24919 blocks in 1.8.9, 1.25220 now) and how far the player slides after letting go.
	 */
	public static final Feature VELOCITY_CUTOFF = Feature.of("velocity_cutoff", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * How entities that touch push each other apart: in 1.8.9 mobs push each other from 0.2 blocks away, and nothing pushes
	 * a player; now they have to touch, and mobs and other players push the player too.
	 */
	public static final Feature ENTITY_PUSH = Feature.of("entity_push", Category.MOVEMENT, Kind.SERVER_RULE);

	/** How air comes back above the water: all of it at once in 1.8.9, within 75 ticks now. */
	public static final Feature AIR_REFILL = Feature.of("air_refill", Category.SERVER_RULES, Kind.SERVER_RULE);

	/** Whether a sword's hit also hurts those next to the target: not in 1.8.9; now it does, on the ground. */
	public static final Feature SWEEP = Feature.of("sweep", Category.SERVER_RULES, Kind.SERVER_RULE);

	/**
	 * How much Mining Fatigue slows breaking: by 0.3 to the power of its level now; in 1.8.9 the levels III and IV took
	 * 0.0027 and 0.00081, ten times as slow. In 1.7.10 each level took away 0.2 of the speed, all of it from level V on.
	 */
	public static final Feature MINING_FATIGUE = Feature.ofAll("mining_fatigue", Category.BLOCKS, Kind.SERVER_RULE);

	/** The sounds of attacking: none in 1.8.9; now strong, sweeping, critical, knockback, and no damage. */
	public static final Feature ATTACK_SOUNDS = Feature.of("attack_sounds", Category.BLOCKS, Kind.DISPLAY);

	/** The sound of putting on armor: none in 1.8.9; now one for each material. */
	public static final Feature ARMOR_SOUNDS = Feature.of("armor_sounds", Category.BLOCKS, Kind.DISPLAY);

	/**
	 * The air bubbles above the hunger bar: in 1.8.9 only underwater and only those that are left; now also while the air
	 * comes back, with empty ones for the air that is gone and a sound when one pops.
	 */
	public static final Feature AIR_BUBBLES = Feature.of("air_bubbles", Category.HUD, Kind.DISPLAY);

	/** Every feature. */
	public static final List<Feature> ALL = Collections.unmodifiableList(Arrays.asList(
			VELOCITY_CUTOFF, ENTITY_PUSH, SWEEP, AIR_REFILL, MINING_FATIGUE, ATTACK_SOUNDS, ARMOR_SOUNDS, AIR_BUBBLES));

	private static final Map<String, Feature> BY_ID = byId();

	private Features() {
	}

	public static Optional<Feature> byId(final String id) {
		return Optional.ofNullable(BY_ID.get(id));
	}

	private static Map<String, Feature> byId() {
		Map<String, Feature> features = new LinkedHashMap<>();
		for (Feature feature : ALL) {
			if (features.put(feature.id(), feature) != null) {
				throw new IllegalStateException("Two features have the id " + feature.id());
			}
		}
		return features;
	}
}
