package com.urntt.version.gametest;

import java.nio.FloatBuffer;
import net.minecraft.client.renderer.GLAllocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Matrix4f;

/** How OpenGL draws at the moment when this is created. */
final class GlState {
	private static final int LARGEST_STATE = 16;

	final Matrix4f place = ModelView.current();
	/** What happens to the coordinates in the texture. */
	final Matrix4f movement = ModelView.read(GL11.GL_TEXTURE_MATRIX);
	final int texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
	final int source = GL11.glGetInteger(GL11.GL_BLEND_SRC);
	final int destination = GL11.glGetInteger(GL11.GL_BLEND_DST);
	final int depth = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
	final int filter = GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER);
	final boolean hasDepth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
	final float lineWidth = GL11.glGetFloat(GL11.GL_LINE_WIDTH);
	/** Red, green, and blue. */
	final float[] color = new float[3];
	final float alpha;

	GlState() {
		FloatBuffer buffer = GLAllocation.createDirectFloatBuffer(LARGEST_STATE);
		GL11.glGetFloat(GL11.GL_CURRENT_COLOR, buffer);
		buffer.get(this.color);
		this.alpha = buffer.get();
	}
}
