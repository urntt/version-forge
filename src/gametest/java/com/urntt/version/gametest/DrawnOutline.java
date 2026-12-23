package com.urntt.version.gametest;

import com.urntt.version.block.BlockShape;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.lwjgl.opengl.GL11;

/** How the game drew the outline of the block that the player aims at. */
public final class DrawnOutline {
	private static volatile BlockShape last;
	private static final AtomicInteger BOXES = new AtomicInteger();
	/** The colors and widths of the lines, in the order in which a frame draws them. */
	private static final Set<String> LINES = Collections.synchronizedSet(new LinkedHashSet<>());

	private DrawnOutline() {
	}

	/** The mod drew the edges of this shape. */
	public static void record(final BlockShape shape) {
		last = shape;
		recordLines();
	}

	/** Vanilla drew a box. */
	public static void recordBox() {
		BOXES.incrementAndGet();
		recordLines();
	}

	private static void recordLines() {
		float[] color = new GlState().color;
		LINES.add(String.format(Locale.ROOT, "%d %d %d, %.1f wide", Math.round(color[0] * 255), Math.round(color[1] * 255),
				Math.round(color[2] * 255), GL11.glGetFloat(GL11.GL_LINE_WIDTH)));
	}

	/** The different lines drawn since {@link #forget}: their red, green, and blue, and their width in pixels. */
	static List<String> lines() {
		synchronized (LINES) {
			return new ArrayList<>(LINES);
		}
	}

	static void forget() {
		LINES.clear();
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
