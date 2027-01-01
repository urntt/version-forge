package com.urntt.version.gametest;

import java.nio.FloatBuffer;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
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
	final boolean hasFog = GL11.glIsEnabled(GL11.GL_FOG);
	final boolean hasTexture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
	final float lineWidth = GL11.glGetFloat(GL11.GL_LINE_WIDTH);
	/** The light from blocks and from the sky, or nothing if it does not matter. */
	final String light = light();
	/** Red, green, and blue. */
	final float[] color = new float[3];
	final float alpha;

	GlState() {
		FloatBuffer buffer = GLAllocation.createDirectFloatBuffer(LARGEST_STATE);
		GL11.glGetFloat(GL11.GL_CURRENT_COLOR, buffer);
		buffer.get(this.color);
		this.alpha = buffer.get();
	}

	private static String light() {
		int unit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
		OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
		boolean isLit = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
		OpenGlHelper.setActiveTexture(unit);
		return isLit ? String.format("%.0f %.0f", OpenGlHelper.lastBrightnessX, OpenGlHelper.lastBrightnessY) : "none";
	}
}
