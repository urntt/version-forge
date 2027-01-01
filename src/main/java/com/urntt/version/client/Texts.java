package com.urntt.version.client;

import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.GameVersion;
import java.util.Locale;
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
	 * Returns how a number of {@code option} is written: a percentage, a time, or "Off" for none, the blocks from one side to
	 * the other, a share of the usual, or the name that the value has.
	 */
	public static String optionValue(final NewerOption option, final int value) {
		switch (option.unit()) {
			case PERCENT:
				return value == 0 ? I18n.format(OFF) : I18n.format(SettingKeys.PERCENT, value);
			case TICKS:
			case STEPS:
				return value == 0 ? I18n.format(OFF) : Integer.toString(value);
			case TENTHS_OF_SECONDS:
				return value == 0 ? I18n.format(OFF) : I18n.format(SettingKeys.SECONDS, String.format(Locale.ROOT, "%.1f", value / 10.0));
			case TWENTIETHS_OF_SECONDS:
				return value == 0 ? I18n.format(OFF) : I18n.format(SettingKeys.SECONDS, String.format(Locale.ROOT, "%.2f", value / 20.0));
			case HUNDREDTHS:
				return String.format(Locale.ROOT, "%.2f", value / 100.0);
			case BLOCKS:
				return I18n.format(SettingKeys.BLOCKS, value);
			case CHUNKS:
				return value == option.defaultValue() ? GameVersion.V1_8_9.id() : I18n.format(SettingKeys.CHUNKS, value);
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
