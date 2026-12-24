package com.urntt.version.data;

import com.google.gson.JsonElement;

/** The numbers that a data pack allows: one, or those from {@code min} to {@code max}, each of which may be missing. */
public final class Range {
	public static final Range ANY = new Range(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);

	private final double min;
	private final double max;

	public Range(final double min, final double max) {
		this.min = min;
		this.max = max;
	}

	/** Reads a range; a missing one allows everything. */
	public static Range parse(final JsonElement json) {
		if (json == null) {
			return ANY;
		}
		if (json.isJsonPrimitive()) {
			double value = json.getAsDouble();
			return new Range(value, value);
		}
		Fields fields = Fields.of(json);
		JsonElement min = fields.take("min");
		JsonElement max = fields.take("max");
		fields.end();
		return new Range(min == null ? ANY.min : min.getAsDouble(), max == null ? ANY.max : max.getAsDouble());
	}

	public boolean contains(final double value) {
		return value >= this.min && value <= this.max;
	}

	/** Whether a distance is in the range, of which only the square is known. */
	public boolean containsRoot(final double square) {
		return (this.min <= 0.0 || square >= this.min * this.min) && this.max >= 0.0 && square <= this.max * this.max;
	}

	public double min() {
		return this.min;
	}

	public double max() {
		return this.max;
	}
}
