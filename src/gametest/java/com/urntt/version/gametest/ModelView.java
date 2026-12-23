package com.urntt.version.gametest;

import java.nio.FloatBuffer;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector4f;

/** Reads the matrix that OpenGL moves and turns what the game draws by. */
final class ModelView {
	private static final int ELEMENTS = 16;

	private ModelView() {
	}

	static Matrix4f current() {
		FloatBuffer buffer = GLAllocation.createDirectFloatBuffer(ELEMENTS);
		GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, buffer);
		Matrix4f matrix = new Matrix4f();
		matrix.load(buffer);
		return matrix;
	}

	/** What {@code change} does to the matrix, which keeps its value. */
	static Matrix4f of(final Runnable change) {
		GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		GlStateManager.pushMatrix();
		GlStateManager.loadIdentity();
		change.run();
		Matrix4f matrix = current();
		GlStateManager.popMatrix();
		return matrix;
	}

	static Vec3 transform(final Matrix4f matrix, final double x, final double y, final double z) {
		Vector4f point = Matrix4f.transform(matrix, new Vector4f((float) x, (float) y, (float) z, 1.0F), null);
		return new Vec3(point.x, point.y, point.z);
	}
}
