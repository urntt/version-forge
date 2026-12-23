package com.urntt.version.client.config;

import com.google.gson.annotations.SerializedName;

/**
 * Decides on which servers without this mod the movement, timing, and server-rule features may be active. On servers it
 * rules out they behave like vanilla, whatever the settings.
 */
public enum MultiplayerMode {
	/** They are never active on servers without the mod. */
	@SerializedName("disabled")
	DISABLED("disabled"),
	/** They may be active only on servers in the server list. */
	@SerializedName("whitelist")
	WHITELIST("whitelist"),
	/** They may be active on every server except those in the server list. */
	@SerializedName("blacklist")
	BLACKLIST("blacklist");

	private final String id;

	MultiplayerMode(final String id) {
		this.id = id;
	}

	/** Translation key of the mode's name. */
	public String labelKey() {
		return SettingKeys.MULTIPLAYER_MODE + "." + this.id;
	}

	/** Translation key of a sentence describing the mode. */
	public String descriptionKey() {
		return this.labelKey() + SettingKeys.DESCRIPTION;
	}
}
