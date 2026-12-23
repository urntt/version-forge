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

	/** The game is about to draw what is in {@code buffer}. */
	public static void record(final WorldRenderer buffer) {
		if (recorded == null) {
			return;
		}
		ByteBuffer bytes = buffer.getByteBuffer();
		VertexFormat format = buffer.getVertexFormat();
		for (int i = 0; i < buffer.getVertexCount(); i++) {
			recorded.add(new Vertex(bytes, i * format.getNextOffset(), format));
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

	/** One vertex, with zeros for what its format lacks. */
	static final class Vertex {
		private static final int ALPHA_BYTE = 3;
		private static final int BYTE = 0xFF;

		final float x;
		final float y;
		final float z;
		final int alpha;
		final float u;
		final float v;

		Vertex(final float x, final float y, final float z, final int alpha, final float u, final float v) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.alpha = alpha;
			this.u = u;
			this.v = v;
		}

		private Vertex(final ByteBuffer bytes, final int start, final VertexFormat format) {
			this(bytes.getFloat(start), bytes.getFloat(start + 4), bytes.getFloat(start + 8),
					format.hasColor() ? bytes.get(start + format.getColorOffset() + ALPHA_BYTE) & BYTE : 0,
					texture(bytes, start, format, 0), texture(bytes, start, format, 4));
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
