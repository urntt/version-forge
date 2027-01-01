package com.urntt.version.client.debug;

import com.urntt.version.client.GameKey;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import java.util.Locale;

/**
 * What F3 does together with other keys, in the order in which F3 and Q list it. The game had such a list from 1.12 on; 26.1
 * no longer has it.
 */
public enum DebugHelp {
	RELOAD_CHUNKS(null, GameKey.RELOAD_CHUNKS),
	HITBOXES(null, GameKey.HITBOXES),
	COPY_LOCATION(Features.DEBUG_KEYS, GameKey.COPY_LOCATION),
	CLEAR_CHAT(null, GameKey.CLEAR_CHAT),
	RENDER_DISTANCE(null, GameKey.RENDER_DISTANCE),
	CHUNK_BORDERS(Features.DEBUG_KEYS, GameKey.CHUNK_BORDERS),
	ADVANCED_TOOLTIPS(null, GameKey.ADVANCED_TOOLTIPS),
	COPY_TARGET(Features.DEBUG_KEYS, GameKey.COPY_TARGET),
	SPECTATE(Features.MODE_SWITCHER, GameKey.SPECTATE),
	PAUSE(null, GameKey.PAUSE),
	HELP(null, GameKey.HELP),
	RELOAD_RESOURCES(null, GameKey.RELOAD_RESOURCES),
	SWITCH_MODE(Features.MODE_SWITCHER, GameKey.SWITCH_MODE);

	private final Feature feature;
	private final GameKey key;

	/** @param feature what has to be newer for it to work, or {@code null} if 1.8.9 has it, too */
	DebugHelp(final Feature feature, final GameKey key) {
		this.feature = feature;
		this.key = key;
	}

	/** @param isReduced whether the debug screen may not show where the player is, which also turns some of them off */
	boolean works(final boolean isReduced) {
		return this.feature == null || DebugKeys.isNewer(this.feature) && !(isReduced && this.feature == Features.DEBUG_KEYS);
	}

	/** The translation key of its line, which the keys are filled in to. */
	public String textKey() {
		return DebugTexts.HELP + "." + this.name().toLowerCase(Locale.ROOT);
	}

	/** What the line says to press. */
	String keys() {
		return GameKey.COMBINATION.keyName() + " + " + this.key.keyName();
	}
}
