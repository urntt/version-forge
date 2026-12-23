package com.urntt.version.feature;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * One low-level behavior that differs between Minecraft versions and can be chosen on its own.
 */
public final class Feature {
	/** The protocol version of a behavior that no server expects. */
	private static final int NEVER = Integer.MAX_VALUE;

	private final String id;
	private final Category category;
	private final Kind kind;
	private final List<GameVersion> versions;
	private final int newerSince;
	/** The version that a preset must not choose, because it behaved like the newest one, or {@code null}. */
	private final GameVersion likeNewest;

	/**
	 * @param id       the id used in configuration files, network payloads, commands, and translation keys
	 * @param category the section of the settings screen the feature is listed in
	 * @param kind     where the feature applies and who decides which version it follows
	 * @param versions the versions whose behavior the feature can reproduce, in release order, including
	 *                 {@link GameVersion#VANILLA}
	 * @param newerSince the protocol version of the first release that behaves like the newest one, or {@link #NEVER}
	 */
	private Feature(final String id, final Category category, final Kind kind, final int newerSince, final GameVersion... versions) {
		this(id, category, kind, newerSince, null, Collections.unmodifiableList(new ArrayList<>(Arrays.asList(versions))));
	}

	private Feature(final String id, final Category category, final Kind kind, final int newerSince, final GameVersion likeNewest,
			final List<GameVersion> versions) {
		this.id = id;
		this.category = category;
		this.kind = kind;
		this.versions = versions;
		this.newerSince = newerSince;
		this.likeNewest = likeNewest;
	}

	/** A feature with the behavior of 1.8.9 and of the newest release; 1.7.10 behaved like 1.8.9. */
	static Feature of(final String id, final Category category, final Kind kind, final int newerSince) {
		return new Feature(id, category, kind, newerSince, GameVersion.V1_8_9, GameVersion.V26_4_1);
	}

	/** A feature that differed in each of the three versions. */
	static Feature ofAll(final String id, final Category category, final Kind kind, final int newerSince) {
		return new Feature(id, category, kind, newerSince, GameVersion.V1_7_10, GameVersion.V1_8_9, GameVersion.V26_4_1);
	}

	/** A feature that differed in 1.7.10 only: the newest release behaves like 1.8.9. */
	static Feature ofOldest(final String id, final Category category, final Kind kind) {
		return new Feature(id, category, kind, NEVER, GameVersion.V1_7_10, GameVersion.V1_8_9);
	}

	/** A display feature with the behavior of 1.8.9 and of the newest release, which no server expects. */
	static Feature display(final String id, final Category category) {
		return new Feature(id, category, Kind.DISPLAY, NEVER, GameVersion.V1_8_9, GameVersion.V26_4_1);
	}

	/** A display feature that differed in each of the three versions. */
	static Feature displayAll(final String id, final Category category) {
		return ofAll(id, category, Kind.DISPLAY, NEVER);
	}

	/** This feature, which {@code version} has no behavior of its own for unless an option chose it, but the newest release's. */
	Feature likeNewestIn(final GameVersion version) {
		return new Feature(this.id, this.category, this.kind, this.newerSince, version, this.versions);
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
	 * The version to choose to get how {@code version} behaved: what the newest one behaves like if it behaved like that, the
	 * version itself if the feature offers it, and {@link GameVersion#VANILLA} otherwise, because a feature offers every
	 * other version that behaved differently from it.
	 */
	public GameVersion behaviorOf(final GameVersion version) {
		if (version == this.likeNewest) {
			return this.behaviorOf(GameVersion.V26_4_1);
		}
		return this.supports(version) ? version : GameVersion.VANILLA;
	}

	/**
	 * The version to choose to get what a server that speaks {@code protocol} expects of its players: the newest release's
	 * behavior from the release on that brought it, 1.7.10's before 1.8, and 1.8.9's otherwise.
	 */
	public GameVersion behaviorAt(final int protocol) {
		if (protocol >= this.newerSince) {
			return this.behaviorOf(GameVersion.V26_4_1);
		}
		return this.behaviorOf(protocol < Protocol.V1_8 ? GameVersion.V1_7_10 : GameVersion.V1_8_9);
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
