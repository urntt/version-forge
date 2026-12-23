package com.urntt.version.client.option;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** An immutable set of values for every {@link NewerOption}. */
public final class OptionValues {
	/** The values at which the game behaves like 1.8.9. */
	public static final OptionValues DEFAULTS = new OptionValues();

	private final int[] values;

	private OptionValues() {
		NewerOption[] options = NewerOption.values();
		this.values = new int[options.length];
		for (NewerOption option : options) {
			this.values[option.ordinal()] = option.defaultValue();
		}
	}

	private OptionValues(final int[] values) {
		this.values = values;
	}

	/** Reads values by the options' ids. What is missing has its default, and what is out of range the nearest value. */
	public static OptionValues fromIds(final Map<String, Integer> ids) {
		OptionValues values = new OptionValues();
		for (NewerOption option : NewerOption.values()) {
			Integer value = ids.get(option.id());
			if (value != null) {
				values.values[option.ordinal()] = option.limit(value);
			}
		}
		return values;
	}

	/** The values by the options' ids. */
	public Map<String, Integer> toIds() {
		Map<String, Integer> ids = new LinkedHashMap<>();
		for (NewerOption option : NewerOption.values()) {
			ids.put(option.id(), this.get(option));
		}
		return ids;
	}

	public int get(final NewerOption option) {
		return this.values[option.ordinal()];
	}

	/** These values with another one for {@code option}. */
	public OptionValues with(final NewerOption option, final int value) {
		int[] values = this.values.clone();
		values[option.ordinal()] = option.limit(value);
		return new OptionValues(values);
	}

	@Override
	public boolean equals(final Object other) {
		return other instanceof OptionValues && Arrays.equals(this.values, ((OptionValues) other).values);
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(this.values);
	}

	@Override
	public String toString() {
		return this.toIds().toString();
	}
}
