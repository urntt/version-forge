package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.check;

import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.RenderGlobal;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** The fog that the game sets up, and its color. */
final class Fog {
	static final int SKY = -1;
	static final int WORLD = 0;
	/** How bright {@link #color} takes the light around the player for, which 1.8.9 darkens the fog with. */
	static final float LIGHT = 0.5F;
	private static final Method SETUP_FOG = Internals.method(EntityRenderer.class, "setupFog", int.class, float.class);
	private static final Method UPDATE_FOG_COLOR = Internals.method(EntityRenderer.class, "updateFogColor", float.class);
	private static final Method RENDER_CLOUDS = Internals.method(EntityRenderer.class, "renderCloudsCheck", RenderGlobal.class, float.class, int.class);
	private static final int LARGEST_STATE = 16;
	private static final double PRECISION = 1.0E-3;

	private Fog() {
	}

	/** Where the fog starts and ends for someone who sees {@code distance} blocks far, or how thick it is. */
	static float[] of(final Minecraft client, final int pass, final float distance) {
		return of(client, pass, distance, 1.0F);
	}

	static float[] of(final Minecraft client, final int pass, final float distance, final float partialTicks) {
		Internals.set(client.entityRenderer, EntityRenderer.class, "farPlaneDistance", distance);
		Internals.call(SETUP_FOG, client.entityRenderer, pass, partialTicks);
		return read();
	}

	/** The fog that is set up right now. */
	static float[] read() {
		return GL11.glGetInteger(GL11.GL_FOG_MODE) == GL11.GL_LINEAR
				? new float[] {GL11.glGetFloat(GL11.GL_FOG_START), GL11.glGetFloat(GL11.GL_FOG_END)} : new float[] {GL11.glGetFloat(GL11.GL_FOG_DENSITY)};
	}

	static String describe(final float[] fog) {
		return fog.length == 2 ? "from " + fog[0] + " to " + fog[1] : String.format("%.2f thick", fog[0]);
	}

	/** Draws the clouds, or lets the world's own renderer of them do it, which sees their fog. */
	static void drawClouds(final Minecraft client) {
		Internals.call(RENDER_CLOUDS, client.entityRenderer, client.renderGlobal, 1.0F, 2);
	}

	/** The color of the fog, half in the dark. */
	static float[] color(final Minecraft client) {
		return color(client, LIGHT);
	}

	/** @param light how bright the game takes the light around the player for */
	static float[] color(final Minecraft client, final float light) {
		for (String field : new String[] {"fogColor1", "fogColor2"}) {
			Internals.set(client.entityRenderer, EntityRenderer.class, field, light);
		}
		return colorNow(client);
	}

	/** The color with the light around the player. */
	static float[] colorNow(final Minecraft client) {
		Internals.call(UPDATE_FOG_COLOR, client.entityRenderer, 1.0F);
		FloatBuffer cleared = BufferUtils.createFloatBuffer(LARGEST_STATE);
		GL11.glGetFloat(GL11.GL_COLOR_CLEAR_VALUE, cleared);
		return new float[] {cleared.get(0), cleared.get(1), cleared.get(2)};
	}

	static void expect(final String when, final float[] fog, final double start, final double end) {
		check(fog.length == 2 && Math.abs(fog[0] - start) < PRECISION && Math.abs(fog[1] - end) < PRECISION, "the fog " + when
				+ " should go from " + start + " to " + end + ", but goes " + describe(fog));
	}

	static void expectColor(final String when, final float[] color, final double red, final double green, final double blue) {
		check(Math.abs(color[0] - red) < PRECISION && Math.abs(color[1] - green) < PRECISION && Math.abs(color[2] - blue) < PRECISION, "the color of the"
				+ " fog " + when + " should be " + red + " " + green + " " + blue + ", was " + Arrays.toString(color));
	}
}
