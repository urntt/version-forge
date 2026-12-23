package com.urntt.version.client;

import net.minecraft.client.resources.I18n;

/**
 * Builds option labels the way vanilla's options screens do, so they match the game's own buttons.
 */
public final class Texts {
	private Texts() {
	}

	/** Returns for example "version: ON", using vanilla's translated ON and OFF. */
	public static String optionStatus(final String captionKey, final boolean value) {
		return labelled(captionKey, I18n.format(value ? "options.on" : "options.off"));
	}

	/** Returns the translated caption followed by {@code value}, for example "Mode: Custom". */
	public static String labelled(final String captionKey, final String value) {
		return I18n.format(captionKey) + ": " + value;
	}
}
