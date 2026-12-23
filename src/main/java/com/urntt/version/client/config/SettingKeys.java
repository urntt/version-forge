package com.urntt.version.client.config;

/**
 * Translation keys of the settings, shared by the configuration screens and the toggle message.
 */
public final class SettingKeys {
	private static final String PREFIX = "options.version.";

	public static final String TITLE = PREFIX + "title";
	public static final String MODE = PREFIX + "mode";

	public static final String SECTION_PRESETS = PREFIX + "section.presets";
	public static final String PRESET = PREFIX + "preset";
	public static final String SECTION_CURRENT = PREFIX + "section.current";
	public static final String SECTION_NEWER_ASSETS = PREFIX + "section.newer_assets";
	public static final String SECTION_DEFAULTS = PREFIX + "section.defaults";
	public static final String SECTION_RESET = PREFIX + "section.reset";
	public static final String SECTION_MULTIPLAYER = PREFIX + "section.multiplayer";

	public static final String ENABLED = PREFIX + "enabled";
	public static final String FOLLOW_SERVER = PREFIX + "follow_server";
	public static final String SUGGESTED = PREFIX + "suggested";

	public static final String NEWER_ASSETS = PREFIX + "newer_assets";

	public static final String SINGLEPLAYER_DEFAULT = PREFIX + "singleplayer_default";
	public static final String MULTIPLAYER_DEFAULT = PREFIX + "multiplayer_default";
	public static final String RESET_ON_WORLD_EXIT = PREFIX + "reset_on_world_exit";
	public static final String RESET_ON_GAME_EXIT = PREFIX + "reset_on_game_exit";

	public static final String MULTIPLAYER_MODE = PREFIX + "multiplayer_mode";
	public static final String MULTIPLAYER_WARNING = MULTIPLAYER_MODE + ".warning";
	public static final String EDIT_SERVERS = PREFIX + "edit_servers";

	public static final String SERVERS_TITLE = PREFIX + "servers.title";
	public static final String SERVERS_ADD = PREFIX + "servers.add";
	public static final String SERVERS_REMOVE = PREFIX + "servers.remove";
	public static final String SERVERS_HINT = PREFIX + "servers.hint";

	/** Suffix of the key that describes a setting, shown as its tooltip. */
	public static final String DESCRIPTION = ".description";

	private SettingKeys() {
	}
}
