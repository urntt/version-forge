package com.urntt.version.client.debug;

import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import java.util.Locale;
import org.lwjgl.input.Keyboard;

/**
 * What F3 does together with other keys, in the order in which F3 and Q list it. The game had such a list from 1.12 on; 26.1
 * no longer has it.
 */
public enum DebugHelp {
	RELOAD_CHUNKS(null, Keyboard.KEY_A),
	HITBOXES(null, Keyboard.KEY_B),
	COPY_LOCATION(Features.DEBUG_KEYS, Keyboard.KEY_C),
	CLEAR_CHAT(null, Keyboard.KEY_D),
	RENDER_DISTANCE(null, Keyboard.KEY_F),
	CHUNK_BORDERS(Features.DEBUG_KEYS, Keyboard.KEY_G),
	ADVANCED_TOOLTIPS(null, Keyboard.KEY_H),
	COPY_TARGET(Features.DEBUG_KEYS, Keyboard.KEY_I),
	SPECTATE(Features.MODE_SWITCHER, Keyboard.KEY_N),
	PAUSE(null, Keyboard.KEY_P),
	HELP(null, Keyboard.KEY_Q),
	RELOAD_RESOURCES(null, Keyboard.KEY_T),
	SWITCH_MODE(Features.MODE_SWITCHER, Keyboard.KEY_F4);

	private final Feature feature;
	private final int key;

	/** @param feature what has to be newer for it to work, or {@code null} if 1.8.9 has it, too */
	DebugHelp(final Feature feature, final int key) {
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
		return "F3 + " + Keyboard.getKeyName(this.key);
	}
}
