package com.urntt.version.client.config;

import com.urntt.version.client.option.OptionValues;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;

/**
 * The values the mod reads. Implemented by the mod's own configuration, by the settings registered with
 * OneConfig, and by the constant {@link VersionValues} sets.
 */
public interface VersionSettings {
	/** The main toggle: while it is off, every feature behaves like vanilla. */
	boolean enabled();

	/**
	 * Where the movement, timing, and server-rule features may be active on servers without the mod, and what a reset
	 * restores, or {@code null} if they may be active everywhere and nothing is reset.
	 */
	SceneRules sceneRules();

	/** The player's own version for each feature. Every frame asks for it many times, so it must be cheap to return. */
	Choices choices();

	/** The player's own value of each option that 1.8.9 lacks. It must be as cheap to return. */
	OptionValues options();

	/** Whether {@code feature} follows the version a server with the mod suggests, instead of the player's own. */
	boolean followsServer(Feature feature);
}
