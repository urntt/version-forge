package com.urntt.version.client.compat.oneconfig;

import com.urntt.version.client.compat.OneConfigBridge;

/**
 * Registers the mod's page with OneConfig. The mod only calls this when OneConfig is installed, so this package is the
 * only place that may reference OneConfig classes.
 */
public final class OneConfigIntegration {
	private OneConfigIntegration() {
	}

	/** @param changeListener runs after every change of the settings OneConfig holds */
	public static void register(final Runnable changeListener) {
		VersionOneConfig config = new VersionOneConfig(changeListener);
		OneConfigBridge.register(config, config::openGui);
	}
}
