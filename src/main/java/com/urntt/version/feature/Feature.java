package com.urntt.version.feature;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * One low-level behavior that differs between Minecraft versions and can be chosen on its own.
 */
public final class Feature {
	private final String id;
	private final Category category;
	private final Kind kind;
	private final List<GameVersion> versions;

	/**
	 * @param id       the id used in configuration files, network payloads, commands, and translation keys
	 * @param category the section of the settings screen the feature is listed in
	 * @param kind     where the feature applies and who decides which version it follows
	 * @param versions the versions whose behavior the feature can reproduce, in release order, including
	 *                 {@link GameVersion#VANILLA}
	 */
	private Feature(final String id, final Category category, final Kind kind, final GameVersion... versions) {
		this.id = id;
		this.category = category;
		this.kind = kind;
		this.versions = Collections.unmodifiableList(new ArrayList<>(Arrays.asList(versions)));
	}

	/** A feature with the behavior of 1.8.9 and of the newest release; 1.7.10 behaved like 1.8.9. */
	static Feature of(final String id, final Category category, final Kind kind) {
		return new Feature(id, category, kind, GameVersion.V1_8_9, GameVersion.V26_4_1);
	}

	/** A feature that differed in each of the three versions, or in 1.7.10 and the newest release alike. */
	static Feature ofAll(final String id, final Category category, final Kind kind) {
		return new Feature(id, category, kind, GameVersion.V1_7_10, GameVersion.V1_8_9, GameVersion.V26_4_1);
	}

	/** A feature that differed in 1.7.10 only: the newest release behaves like 1.8.9. */
	static Feature ofOldest(final String id, final Category category, final Kind kind) {
		return new Feature(id, category, kind, GameVersion.V1_7_10, GameVersion.V1_8_9);
	}

	public String id() {
		return this.id;
	}

	public Category category() {
		return this.category;
	}

	public Kind kind() {
		return this.kind;
	}

	/** The versions whose behavior the feature can reproduce, in release order. */
	public List<GameVersion> versions() {
		return this.versions;
	}

	public boolean supports(final GameVersion version) {
		return this.versions.contains(version);
	}

	/**
	 * The version to choose to get how {@code version} behaved: the version itself if the feature offers it, and
	 * {@link GameVersion#VANILLA} otherwise, because a feature offers every version that behaved differently from it.
	 */
	public GameVersion behaviorOf(final GameVersion version) {
		return this.supports(version) ? version : GameVersion.VANILLA;
	}

	/** The translation key of the feature's name. */
	public String nameKey() {
		return "feature.version." + this.id;
	}

	/** The translation key of what the feature changes, shown in its tooltip. */
	public String descriptionKey() {
		return this.nameKey() + ".description";
	}

	/** The translation key of how the feature behaves in {@code version}. */
	public String behaviorKey(final GameVersion version) {
		return this.nameKey() + "." + version.id();
	}

	@Override
	public String toString() {
		return this.id;
	}
}
