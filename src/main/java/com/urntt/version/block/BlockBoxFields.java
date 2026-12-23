package com.urntt.version.block;

/** The fields of a block that hold its box, for {@link BlockBoxes}. {@code side} counts from {@code minX} to {@code maxZ}. */
public interface BlockBoxFields {
	double version$rawSide(int side);

	void version$rawSetSide(int side, double value);
}
