package com.urntt.version.feature;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * An immutable choice of version for each feature. Features without an entry behave like vanilla.
 */
public final class Choices {
	/** Every feature on the version this mod runs on, that is, vanilla. */
	public static final Choices VANILLA = new Choices(new HashMap<>());

	private final Map<Feature, GameVersion> versions;

	/** @param versions the entries that differ from vanilla; this object takes the map over */
	private Choices(final Map<Feature, GameVersion> versions) {
		this.versions = versions;
	}

	/** Every feature set to how {@code version} behaved, see {@link Feature#behaviorOf}. */
	public static Choices preset(final GameVersion version) {
		Map<Feature, GameVersion> versions = new HashMap<>();
		for (Feature feature : Features.ALL) {
			versions.put(feature, feature.behaviorOf(version));
		}
		return of(versions);
	}

	/** Every feature set to what a server that speaks {@code protocol} expects, see {@link Feature#behaviorAt}. */
	public static Choices expectedAt(final int protocol) {
		Map<Feature, GameVersion> versions = new HashMap<>();
		for (Feature feature : Features.ALL) {
			versions.put(feature, feature.behaviorAt(protocol));
		}
		return of(versions);
	}

	/** The given versions, leaving out those a feature does not support. */
	public static Choices of(final Map<Feature, GameVersion> versions) {
		Map<Feature, GameVersion> supported = new HashMap<>();
		for (Map.Entry<Feature, GameVersion> entry : versions.entrySet()) {
			if (entry.getKey().supports(entry.getValue()) && entry.getValue() != GameVersion.VANILLA) {
				supported.put(entry.getKey(), entry.getValue());
			}
		}
		return supported.isEmpty() ? VANILLA : new Choices(supported);
	}

	/**
	 * Reads choices by id, as configuration files and network payloads store them. Unknown features and versions are
	 * ignored, so data from a newer or older mod version still loads.
	 */
	public static Choices fromIds(final Map<String, String> ids) {
		Map<Feature, GameVersion> versions = new HashMap<>();
		for (Map.Entry<String, String> entry : ids.entrySet()) {
			Optional<Feature> feature = Features.byId(entry.getKey());
			Optional<GameVersion> version = GameVersion.byId(entry.getValue());
			if (feature.isPresent() && version.isPresent()) {
				versions.put(feature.get(), version.get());
			}
		}
		return of(versions);
	}

	/** The choices by id, for every feature of the registry, in its order. */
	public Map<String, String> toIds() {
		Map<String, String> ids = new LinkedHashMap<>();
		for (Feature feature : Features.ALL) {
			ids.put(feature.id(), this.get(feature).id());
		}
		return ids;
	}

	public GameVersion get(final Feature feature) {
		GameVersion version = this.versions.get(feature);
		return version == null ? GameVersion.VANILLA : version;
	}

	public Choices with(final Feature feature, final GameVersion version) {
		Map<Feature, GameVersion> changed = new HashMap<>(this.versions);
		changed.put(feature, version);
		return of(changed);
	}

	@Override
	public boolean equals(final Object other) {
		return other instanceof Choices && ((Choices) other).versions.equals(this.versions);
	}

	@Override
	public int hashCode() {
		return this.versions.hashCode();
	}

	@Override
	public String toString() {
		return "Choices" + this.toIds();
	}
}
