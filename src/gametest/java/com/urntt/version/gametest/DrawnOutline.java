package com.urntt.version.gametest;

import com.urntt.version.block.BlockShape;
import java.util.concurrent.atomic.AtomicInteger;

/** How the game drew the outline of the block that the player aims at. */
public final class DrawnOutline {
	private static volatile BlockShape last;
	private static final AtomicInteger BOXES = new AtomicInteger();

	private DrawnOutline() {
	}

	/** The mod drew the edges of this shape. */
	public static void record(final BlockShape shape) {
		last = shape;
	}

	/** Vanilla drew a box. */
	public static void recordBox() {
		BOXES.incrementAndGet();
	}

	static void forget() {
		last = null;
		BOXES.set(0);
	}

	/** What was drawn since {@link #forget}: the height of a shape in sixteenths, a box, or nothing. */
	static String describe() {
		BlockShape shape = last;
		if (shape != null) {
			return "a shape " + shape.bounds().maxY * 16.0 + " high" + (BOXES.get() > 0 ? " and a box" : "");
		}
		return BOXES.get() > 0 ? "a box" : "nothing";
	}
}
