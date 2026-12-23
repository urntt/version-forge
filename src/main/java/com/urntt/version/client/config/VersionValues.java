package com.urntt.version.client.config;

import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * An immutable set of settings.
 */
public final class VersionValues implements VersionSettings {
	/** The defaults of the mod's own settings: everything behaves like vanilla, following the server. */
	public static final VersionValues DEFAULTS = new VersionValues(true, SceneRules.DEFAULTS, Choices.VANILLA,
			Collections.<Feature>emptySet());

	/** Applied in disabled mode: the main toggle is off, so every feature behaves like vanilla. */
	public static final VersionValues DISABLED = new VersionValues(false, SceneRules.DEFAULTS, Choices.VANILLA,
			Collections.<Feature>emptySet());

	/**
	 * The defaults of the settings registered with OneConfig: the main toggle is off, and there are no scene rules,
	 * because OneConfig's profiles take their place.
	 */
	public static final VersionValues ONECONFIG_DEFAULTS = new VersionValues(false, null, Choices.VANILLA,
			Collections.<Feature>emptySet());

	private final boolean enabled;
	private final SceneRules sceneRules;
	private final Choices choices;
	private final Set<Feature> declined;

	/**
	 * @param enabled    the main toggle
	 * @param sceneRules where the movement, timing, and server-rule features may be active and what a reset restores, or
	 *                   {@code null} for everywhere and nothing
	 * @param choices    the player's own version for each feature
	 * @param declined   the features that keep the player's own version on servers with the mod
	 */
	public VersionValues(final boolean enabled, final SceneRules sceneRules, final Choices choices,
			final Set<Feature> declined) {
		this.enabled = enabled;
		this.sceneRules = sceneRules;
		this.choices = choices;
		this.declined = Collections.unmodifiableSet(new HashSet<>(declined));
	}

	/** Copies the current values of {@code settings}. */
	public static VersionValues copyOf(final VersionSettings settings) {
		Set<Feature> declined = new HashSet<>();
		for (Feature feature : Features.ALL) {
			if (!settings.followsServer(feature)) {
				declined.add(feature);
			}
		}
		return new VersionValues(settings.enabled(), settings.sceneRules(), settings.choices(), declined);
	}

	@Override
	public boolean enabled() {
		return this.enabled;
	}

	@Override
	public SceneRules sceneRules() {
		return this.sceneRules;
	}

	@Override
	public Choices choices() {
		return this.choices;
	}

	@Override
	public boolean followsServer(final Feature feature) {
		return !this.declined.contains(feature);
	}

	@Override
	public boolean equals(final Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof VersionValues)) {
			return false;
		}
		VersionValues values = (VersionValues) other;
		return this.enabled == values.enabled && Objects.equals(this.sceneRules, values.sceneRules)
				&& this.choices.equals(values.choices) && this.declined.equals(values.declined);
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.enabled, this.sceneRules, this.choices, this.declined);
	}

	@Override
	public String toString() {
		return "VersionValues[enabled=" + this.enabled + ", sceneRules=" + this.sceneRules + ", choices=" + this.choices
				+ ", declined=" + this.declined + "]";
	}
}
