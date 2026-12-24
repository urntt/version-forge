package com.urntt.version.gametest;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;

/**
 * Where and with what part of its texture something is drawn, from where the drawing starts. OpenGL itself tells it, so that
 * it includes display lists and all movements.
 */
final class DrawnShape {
	/** How far from the start shapes are seen. */
	private static final double REACH = 4.0;
	private static final int PIXELS = 512;
	private static final int LARGEST_ANSWER = 1 << 16;
	/** Place, color, and the place in the texture. */
	private static final int VERTEX_LENGTH = 11;
	private static final int TEXTURE_START = 7;

	private DrawnShape() {
	}

	/** The polygons that {@code draw} draws; each vertex has x, y, z, and the two coordinates in the texture. */
	static List<List<float[]>> of(final Runnable draw) {
		FloatBuffer answer = GLAllocation.createDirectFloatBuffer(LARGEST_ANSWER);
		GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
		GlStateManager.matrixMode(GL11.GL_PROJECTION);
		GlStateManager.pushMatrix();
		GlStateManager.loadIdentity();
		GlStateManager.ortho(-REACH, REACH, -REACH, REACH, -REACH, REACH);
		GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		GlStateManager.pushMatrix();
		GlStateManager.loadIdentity();
		GL11.glViewport(0, 0, PIXELS, PIXELS);
		GlStateManager.disableCull();
		GL11.glFeedbackBuffer(GL11.GL_3D_COLOR_TEXTURE, answer);
		GL11.glRenderMode(GL11.GL_FEEDBACK);
		int length;
		try {
			draw.run();
		} finally {
			length = GL11.glRenderMode(GL11.GL_RENDER);
			GlStateManager.enableCull();
			GlStateManager.popMatrix();
			GlStateManager.matrixMode(GL11.GL_PROJECTION);
			GlStateManager.popMatrix();
			GlStateManager.matrixMode(GL11.GL_MODELVIEW);
			GL11.glPopAttrib();
		}
		return read(answer, length);
	}

	private static List<List<float[]>> read(final FloatBuffer answer, final int length) {
		List<List<float[]>> polygons = new ArrayList<>();
		for (int i = 0; i < length;) {
			if (answer.get(i++) != GL11.GL_POLYGON_TOKEN) {
				throw new AssertionError("Only polygons should be drawn");
			}
			int count = (int) answer.get(i++);
			List<float[]> polygon = new ArrayList<>();
			for (int vertex = 0; vertex < count; vertex++, i += VERTEX_LENGTH) {
				polygon.add(new float[] {place(answer.get(i)), place(answer.get(i + 1)), (float) (REACH - 2.0 * REACH * answer.get(i + 2)),
						answer.get(i + TEXTURE_START), answer.get(i + TEXTURE_START + 1)});
			}
			polygons.add(polygon);
		}
		return polygons;
	}

	private static float place(final float pixel) {
		return (float) (pixel / PIXELS * 2.0 * REACH - REACH);
	}

	/** The boxes that {@code draw} draws; each is what it covers of x, y, z, and the texture, first where it starts, then where it ends. */
	static List<float[][]> boxes(final Runnable draw) {
		List<float[][]> boxes = new ArrayList<>();
		List<float[]> vertices = new ArrayList<>();
		int corners = 0;
		for (List<float[]> polygon : of(draw)) {
			vertices.addAll(polygon);
			// Some drivers cut the sides in two triangles.
			corners += (polygon.size() - 2) * 2;
			if (corners == 24) {
				boxes.add(new float[][] {edge(vertices, 1), edge(vertices, -1)});
				vertices.clear();
				corners = 0;
			}
		}
		return boxes;
	}

	private static float[] edge(final List<float[]> vertices, final int side) {
		float[] edge = vertices.get(0).clone();
		for (float[] vertex : vertices) {
			for (int i = 0; i < edge.length; i++) {
				edge[i] = side > 0 ? Math.min(edge[i], vertex[i]) : Math.max(edge[i], vertex[i]);
			}
		}
		return edge;
	}
}
