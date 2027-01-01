package com.urntt.version.gametest;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.renderer.vertex.VertexFormatElement;

/** Remembers the vertices drawn during a task on the client thread, see {@code mixin.TessellatorMixin}. */
public final class DrawnVertices {
	private static List<Vertex> recorded;
	private static List<Batch> batches;

	private DrawnVertices() {
	}

	/** What {@code draw} draws. */
	static List<Vertex> of(final Runnable draw) {
		recorded = new ArrayList<>();
		try {
			draw.run();
			return recorded;
		} finally {
			recorded = null;
		}
	}

	/** What {@code draw} draws, one element for each time it calls OpenGL. */
	static List<Batch> batches(final Runnable draw) {
		batches = new ArrayList<>();
		try {
			of(draw);
			return batches;
		} finally {
			batches = null;
		}
	}

	/** How many batches {@link #batches} has seen by now. */
	static int batchCount() {
		return batches == null ? 0 : batches.size();
	}

	/** The game is about to draw what is in {@code buffer}. */
	public static void record(final WorldRenderer buffer) {
		if (recorded == null) {
			return;
		}
		ByteBuffer bytes = buffer.getByteBuffer();
		VertexFormat format = buffer.getVertexFormat();
		int first = recorded.size();
		for (int i = 0; i < buffer.getVertexCount(); i++) {
			recorded.add(new Vertex(bytes, i * format.getNextOffset(), format));
		}
		if (batches != null) {
			batches.add(new Batch(new ArrayList<>(recorded.subList(first, recorded.size()))));
		}
	}

	/** Four vertices each, in their order, as text to compare. */
	static List<String> quads(final List<Vertex> vertices, final String format) {
		List<String> quads = new ArrayList<>();
		for (int i = 0; i + 3 < vertices.size(); i += 4) {
			StringBuilder quad = new StringBuilder();
			for (Vertex vertex : vertices.subList(i, i + 4)) {
				quad.append(vertex.describe(format)).append("; ");
			}
			quads.add(quad.toString());
		}
		Collections.sort(quads);
		return quads;
	}

	/** Vertices that are drawn at once, and how OpenGL draws them. */
	static final class Batch {
		final List<Vertex> vertices;
		final GlState state = new GlState();

		private Batch(final List<Vertex> vertices) {
			this.vertices = vertices;
		}
	}

	/** One vertex, with zeros for what its format lacks. */
	static final class Vertex {
		private static final int ALPHA_BYTE = 3;
		private static final int BYTE = 0xFF;

		final float x;
		final float y;
		final float z;
		/** Red, green, and blue, from the highest byte to the lowest. */
		final int color;
		final int alpha;
		final float u;
		final float v;

		Vertex(final float x, final float y, final float z, final int alpha, final float u, final float v) {
			this(x, y, z, 0, alpha, u, v);
		}

		private Vertex(final float x, final float y, final float z, final int color, final int alpha, final float u, final float v) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.color = color;
			this.alpha = alpha;
			this.u = u;
			this.v = v;
		}

		private Vertex(final ByteBuffer bytes, final int start, final VertexFormat format) {
			this(bytes.getFloat(start), bytes.getFloat(start + 4), bytes.getFloat(start + 8),
					color(bytes, start, format, 0) << 16 | color(bytes, start, format, 1) << 8 | color(bytes, start, format, 2),
					color(bytes, start, format, ALPHA_BYTE),
					texture(bytes, start, format, 0), texture(bytes, start, format, 4));
		}

		private static int color(final ByteBuffer bytes, final int start, final VertexFormat format, final int offset) {
			return format.hasColor() ? bytes.get(start + format.getColorOffset() + offset) & BYTE : 0;
		}

		private static float texture(final ByteBuffer bytes, final int start, final VertexFormat format, final int offset) {
			return format.getElements().stream().anyMatch(element -> element.getUsage() == VertexFormatElement.EnumUsage.UV)
					? bytes.getFloat(start + format.getUvOffsetById(0) + offset) : 0.0F;
		}

		private String describe(final String format) {
			// Without a zero that has a sign.
			return String.format(Locale.ROOT, format, this.x + 0.0F, this.y + 0.0F, this.z + 0.0F, this.alpha, this.u, this.v);
		}
	}
}
