package com.urntt.version.client.config;

import com.google.gson.annotations.SerializedName;

/**
 * Where the settings come from.
 */
public enum ConfigMode {
	/** Every feature behaves like vanilla, and the toggle key changes nothing. */
	@SerializedName("disabled")
	DISABLED("disabled"),

	/** The mod's own settings apply. */
	@SerializedName("custom")
	CUSTOM("custom"),

	/** The settings registered with OneConfig apply. */
	@SerializedName("oneconfig")
	ONECONFIG("oneconfig");

	private final String id;

	ConfigMode(final String id) {
		this.id = id;
	}

	/** Translation key of the mode's name. */
	public String labelKey() {
		return SettingKeys.MODE + "." + this.id;
	}

	/** Translation key of a sentence describing the mode. */
	public String descriptionKey() {
		return this.labelKey() + SettingKeys.DESCRIPTION;
	}
}
