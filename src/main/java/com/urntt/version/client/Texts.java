package com.urntt.version.client;

import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.option.NewerOption;
import net.minecraft.client.resources.I18n;

/**
 * Builds option labels the way vanilla's options screens do, so they match the game's own buttons.
 */
public final class Texts {
	private static final String OFF = "options.off";

	private Texts() {
	}

	/** Returns for example "version: ON", using vanilla's translated ON and OFF. */
	public static String optionStatus(final String captionKey, final boolean value) {
		return labelled(captionKey, I18n.format(value ? "options.on" : OFF));
	}

	/**
	 * Returns how a number of {@code option} is written: a percentage or a number of ticks, or "Off" for none, the blocks
	 * from one side to the other, or the name that the value has.
	 */
	public static String optionValue(final NewerOption option, final int value) {
		switch (option.unit()) {
			case PERCENT:
				return value == 0 ? I18n.format(OFF) : I18n.format(SettingKeys.PERCENT, value);
			case TICKS:
				return value == 0 ? I18n.format(OFF) : Integer.toString(value);
			case BLOCKS_AROUND:
				int width = 2 * value + 1;
				return I18n.format(SettingKeys.SQUARE, width, width);
			default:
				return I18n.format(option.valueKeys().get(value));
		}
	}

	/** Returns the translated caption followed by {@code value}, for example "Mode: Custom". */
	public static String labelled(final String captionKey, final String value) {
		return I18n.format(captionKey) + ": " + value;
	}
}
