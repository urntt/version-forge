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
		return read(GL11.GL_MODELVIEW_MATRIX);
	}

	/** One of OpenGL's current matrices. */
	static Matrix4f read(final int name) {
		FloatBuffer buffer = GLAllocation.createDirectFloatBuffer(ELEMENTS);
		GL11.glGetFloat(name, buffer);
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

	/** What the given changes do one after the other. */
	static Matrix4f multiply(final Matrix4f... changes) {
		Matrix4f product = new Matrix4f();
		for (Matrix4f change : changes) {
			Matrix4f.mul(product, change, product);
		}
		return product;
	}

	/** What undoes {@code change}, which it does not alter. */
	static Matrix4f undo(final Matrix4f change) {
		return Matrix4f.invert(change, null);
	}

	/** The largest difference between two elements of the matrices. */
	static double difference(final Matrix4f first, final Matrix4f second) {
		float[] left = elements(first);
		float[] right = elements(second);
		double difference = 0.0;
		for (int i = 0; i < ELEMENTS; i++) {
			difference = Math.max(difference, Math.abs(left[i] - right[i]));
		}
		return difference;
	}

	private static float[] elements(final Matrix4f matrix) {
		FloatBuffer buffer = FloatBuffer.allocate(ELEMENTS);
		matrix.store(buffer);
		return buffer.array();
	}

	static Vec3 transform(final Matrix4f matrix, final double x, final double y, final double z) {
		Vector4f point = Matrix4f.transform(matrix, new Vector4f((float) x, (float) y, (float) z, 1.0F), null);
		return new Vec3(point.x, point.y, point.z);
	}
}
