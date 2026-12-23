package com.urntt.version.client.compat;

import com.urntt.version.client.config.EditableSettings;
import com.urntt.version.client.config.SceneRules;
import com.urntt.version.client.config.VersionValues;
import com.urntt.version.client.option.OptionValues;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;

/** Stands in for the settings OneConfig holds. */
final class FakeOneConfig implements EditableSettings {
	private boolean enabled = VersionValues.ONECONFIG_DEFAULTS.enabled();

	@Override
	public boolean enabled() {
		return this.enabled;
	}

	@Override
	public void setEnabled(final boolean enabled) {
		this.enabled = enabled;
	}

	@Override
	public SceneRules sceneRules() {
		return VersionValues.ONECONFIG_DEFAULTS.sceneRules();
	}

	@Override
	public Choices choices() {
		return VersionValues.ONECONFIG_DEFAULTS.choices();
	}

	@Override
	public OptionValues options() {
		return VersionValues.ONECONFIG_DEFAULTS.options();
	}

	@Override
	public boolean followsServer(final Feature feature) {
		return VersionValues.ONECONFIG_DEFAULTS.followsServer(feature);
	}
}
