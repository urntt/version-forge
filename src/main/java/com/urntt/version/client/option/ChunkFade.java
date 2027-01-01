package com.urntt.version.client.option;

import com.urntt.version.client.ClientProxy;
import java.nio.FloatBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;

/**
 * {@link NewerOption#CHUNK_FADE}: new sections of chunks appear out of the color of the fog, as in 26.4.1
 * ({@code RenderSection.getVisibility}, {@code terrain.vsh}), which lets its shader mix both. Here a third texture does it:
 * OpenGL mixes what it has drawn so far with one color for each section.
 */
public final class ChunkFade {
	private static final int MILLISECONDS = 50;
	private static final float LENGTH = 16.0F;
	/** Sections nearer than this are never faded, and from twice as far away on they are in full. */
	private static final float NEAR = 16.0F;
	/** How much of a section must be seen before the entities in it are. */
	private static final float ENOUGH_FOR_ENTITIES = 0.3F;
	private static final int WHITE = 0xFFFFFFFF;

	private final FloatBuffer color = GLAllocation.createDirectFloatBuffer(4);
	private DynamicTexture white;
	private long duration;
	private long now;
	private boolean isMixing;

	/** The sections of one layer are drawn next. */
	public void startLayer() {
		this.duration = duration();
		this.now = Minecraft.getSystemTime();
	}

	/** {@code section} is drawn next, whose corner with the lowest coordinates is so far from the camera. */
	public void startSection(final RenderChunk section, final double x, final double y, final double z) {
		if (this.duration == 0L) {
			return;
		}
		float shown = this.shown((FadingSection) section);
		if (shown < 1.0F) {
			double awayX = Math.max(0.0, Math.max(x, -x - LENGTH));
			double awayY = Math.max(0.0, Math.max(y, -y - LENGTH));
			double awayZ = Math.max(0.0, Math.max(z, -z - LENGTH));
			float away = MathHelper.sqrt_double(awayX * awayX + awayY * awayY + awayZ * awayZ);
			shown = 1.0F + (shown - 1.0F) * MathHelper.clamp_float((away - NEAR) / NEAR, 0.0F, 1.0F);
		}
		if (shown < 1.0F) {
			this.mix(shown);
		} else if (this.isMixing) {
			this.stopMixing();
		}
	}

	public void endLayer() {
		if (this.isMixing) {
			this.stopMixing();
		}
		this.duration = 0L;
	}

	/** Whether enough of {@code section} is seen to draw the entities in it. */
	public static boolean showsEntities(final FadingSection section) {
		long duration = duration();
		return duration == 0L || shown(section, Minecraft.getSystemTime(), duration) >= ENOUGH_FOR_ENTITIES;
	}

	/** Whether any section can hide entities right now. */
	public static boolean isOn() {
		return duration() > 0L;
	}

	private static long duration() {
		return (long) NewerOption.CHUNK_FADE.value() * MILLISECONDS;
	}

	private float shown(final FadingSection section) {
		return shown(section, this.now, this.duration);
	}

	private static float shown(final FadingSection section, final long now, final long duration) {
		long since = section.version$shownSince();
		return since == 0L ? 0.0F : MathHelper.clamp_float((now - since) / (float) duration, 0.0F, 1.0F);
	}

	private void mix(final float shown) {
		GlStateManager.setActiveTexture(OpenGlHelper.GL_TEXTURE2);
		if (!this.isMixing) {
			this.isMixing = true;
			if (this.white == null) {
				this.white = new DynamicTexture(1, 1);
				this.white.getTextureData()[0] = WHITE;
				this.white.updateDynamicTexture();
			}
			GlStateManager.enableTexture2D();
			GlStateManager.bindTexture(this.white.getGlTextureId());
			environment(GL11.GL_TEXTURE_ENV_MODE, GL13.GL_COMBINE);
			environment(GL13.GL_COMBINE_RGB, GL13.GL_INTERPOLATE);
			environment(GL15.GL_SRC0_RGB, GL13.GL_PREVIOUS);
			environment(GL13.GL_OPERAND0_RGB, GL11.GL_SRC_COLOR);
			environment(GL15.GL_SRC1_RGB, GL13.GL_CONSTANT);
			environment(GL13.GL_OPERAND1_RGB, GL11.GL_SRC_COLOR);
			environment(GL15.GL_SRC2_RGB, GL13.GL_CONSTANT);
			environment(GL13.GL_OPERAND2_RGB, GL11.GL_SRC_ALPHA);
			environment(GL13.GL_COMBINE_ALPHA, GL11.GL_REPLACE);
			environment(GL15.GL_SRC0_ALPHA, GL13.GL_PREVIOUS);
			environment(GL13.GL_OPERAND0_ALPHA, GL11.GL_SRC_ALPHA);
		}
		float[] fog = ClientProxy.worldFog().color();
		this.color.clear();
		this.color.put(fog).put(shown).flip();
		GL11.glTexEnv(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_COLOR, this.color);
		GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
	}

	private void stopMixing() {
		this.isMixing = false;
		GlStateManager.setActiveTexture(OpenGlHelper.GL_TEXTURE2);
		environment(GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
		GlStateManager.bindTexture(0);
		GlStateManager.disableTexture2D();
		GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
	}

	private static void environment(final int what, final int value) {
		GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, what, value);
	}
}
