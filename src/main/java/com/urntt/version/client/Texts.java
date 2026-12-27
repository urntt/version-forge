package com.urntt.version.client;

import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.option.NewerOption;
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

	/**
	 * Returns how a number of {@code option} is written: a percentage or "Off", the blocks from one side to the other,
	 * or the name that the value has.
	 */
	public static String optionValue(final NewerOption option, final int value) {
		if (option.isPercentage()) {
			return value == 0 ? I18n.format("options.off") : I18n.format(SettingKeys.PERCENT, value);
		}
		if (!option.valueKeys().isEmpty()) {
			return I18n.format(option.valueKeys().get(value));
		}
		int width = 2 * value + 1;
		return I18n.format(SettingKeys.SQUARE, width, width);
	}

	/** Returns the translated caption followed by {@code value}, for example "Mode: Custom". */
	public static String labelled(final String captionKey, final String value) {
		return I18n.format(captionKey) + ": " + value;
	}
}
