package com.urntt.version.feature;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * A Minecraft version whose behavior a feature can reproduce, in release order.
 *
 * <p>Its id is also its name. {@link #V26_4_1} stands for the newest release, whose code the newer behavior is taken
 * from.
 */
public enum GameVersion {
	V1_7_10("1.7.10"),
	V1_8_9("1.8.9"),
	V26_4_1("26.4.1");

	/** The version this mod runs on. A feature that follows it leaves the game alone. */
	public static final GameVersion VANILLA = V1_8_9;

	/** Every version, the newest first, as the presets are listed. */
	public static final List<GameVersion> NEWEST_FIRST = newestFirst();

	private final String id;

	GameVersion(final String id) {
		this.id = id;
	}

	/** The version's name, used in configuration files, network payloads, commands, and translation keys, and shown. */
	public String id() {
		return this.id;
	}

	public static Optional<GameVersion> byId(final String id) {
		for (GameVersion version : values()) {
			if (version.id.equals(id)) {
				return Optional.of(version);
			}
		}
		return Optional.empty();
	}

	private static List<GameVersion> newestFirst() {
		List<GameVersion> versions = new ArrayList<>();
		Collections.addAll(versions, values());
		Collections.reverse(versions);
		return Collections.unmodifiableList(versions);
	}
}
