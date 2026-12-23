package com.urntt.version.client.compat;

import com.urntt.version.VersionMod;
import com.urntt.version.client.config.EditableSettings;
import java.util.Optional;

/**
 * Connects the mod to its optional OneConfig integration without referencing OneConfig classes. The integration in
 * {@code compat.oneconfig} registers itself here when the mod finds OneConfig installed, so while OneConfig is not
 * installed nothing is registered and OneConfig mode is unavailable.
 */
public final class OneConfigBridge {
	/** OneConfig's mod id. */
	public static final String MOD_ID = "oneconfig";

	/**
	 * The name of OneConfig's file for this mod, which OneConfig keeps in each of its profiles. The name keeps it apart
	 * from the mod's own {@code version.json}.
	 */
	public static final String CONFIG_FILE_NAME = VersionMod.MOD_ID + "-oneconfig.json";

	private static EditableSettings settings;
	private static Runnable openPage;

	private OneConfigBridge() {
	}

	/**
	 * Called by the OneConfig integration once its settings are registered with OneConfig.
	 *
	 * @param settings the settings OneConfig holds
	 * @param openPage opens the mod's page in OneConfig
	 */
	public static void register(final EditableSettings settings, final Runnable openPage) {
		OneConfigBridge.settings = settings;
		OneConfigBridge.openPage = openPage;
	}

	/** Whether OneConfig is installed and holds this mod's settings. */
	public static boolean isAvailable() {
		return settings != null;
	}

	/** The settings OneConfig holds, if it is available. */
	public static Optional<EditableSettings> settings() {
		return Optional.ofNullable(settings);
	}

	/** Opens the mod's page in OneConfig, if OneConfig is available. */
	public static void openPage() {
		if (openPage != null) {
			openPage.run();
		}
	}

	/** Forgets the registered integration, so unit tests can start without OneConfig. */
	static void clear() {
		settings = null;
		openPage = null;
	}
}
