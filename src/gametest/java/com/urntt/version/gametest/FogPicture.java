package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Matrix4f;

/**
 * A picture of the flat ground that the game draws without any fog, to compare others with. How far away every pixel is
 * follows from the depth that OpenGL has kept, and how thick the fog is there from its color.
 */
final class FogPicture {
	private static final int COLORS = 3;
	private static final int BYTE = 0xFF;
	private static final int LARGEST_STATE = 16;
	private static final float PITCH = 6.0F;
	/** Pixels to leave out between two that are looked at. */
	private static final int STEP = 3;
	/** Of 255, for the rounding of both pictures. */
	private static final double PRECISION = 2.5;
	/** OpenGL works the fog out at the corners of blocks, so where it begins or ends, the one between them differs. */
	private static final double AROUND_CHANGE = 1.5;
	private static final double GROUND_PRECISION = 0.05;
	private static final int LEAST_PIXELS = 2000;
	private static final int LEAST_FAR_PIXELS = 100;

	private final Minecraft client;
	private final float yaw;
	private final int width;
	private final int height;
	private final int[] plain;
	private final FloatBuffer plainDepths;

	FogPicture(final Minecraft client, final float yaw) {
		this.client = client;
		this.yaw = yaw;
		this.width = client.displayWidth;
		this.height = client.displayHeight;
		NoFog none = new NoFog();
		MinecraftForge.EVENT_BUS.register(none);
		Settings.chooseNow(Features.DISTANCE_FOG, GameVersion.VANILLA);
		this.plain = this.draw();
		this.plainDepths = this.depths();
		MinecraftForge.EVENT_BUS.unregister(none);
	}

	/**
	 * Draws the ground with fog.
	 *
	 * @param thickness how thick the fog should be at a place
	 * @param start where it gets thick suddenly
	 * @param end where nothing else is seen
	 */
	void check(final String what, final ToDoubleFunction<Seen> thickness, final double start, final double end) {
		int[] foggy = this.draw();
		FloatBuffer fogColor = BufferUtils.createFloatBuffer(LARGEST_STATE);
		GL11.glGetFloat(GL11.GL_FOG_COLOR, fogColor);
		FloatBuffer depths = this.depths();
		Matrix4f projection = ModelView.read(GL11.GL_PROJECTION_MATRIX);
		int pixels = 0;
		int farPixels = 0;
		double worst = 0.0;
		double sum = 0.0;
		String worstPlace = "nowhere";
		for (int i = 0; i < this.width * this.height; i += STEP) {
			if (depths.get(i) != this.plainDepths.get(i)) {
				// A part of the world that was not there yet.
				continue;
			}
			Seen seen = this.seen(i, depths.get(i), projection);
			if (Math.abs(seen.up + this.client.thePlayer.getEyeHeight() + this.client.thePlayer.posY - Course.GROUND) > GROUND_PRECISION
					|| Math.abs(seen.flat - start) < AROUND_CHANGE || Math.abs(seen.flat - end) < AROUND_CHANGE) {
				continue;
			}
			double thick = Math.max(0.0, Math.min(thickness.applyAsDouble(seen), 1.0));
			pixels++;
			farPixels += seen.flat > start ? 1 : 0;
			for (int color = 0; color < COLORS; color++) {
				double expected = this.plain[i * COLORS + color] * (1.0 - thick) + fogColor.get(color) * BYTE * thick;
				double difference = Math.abs(expected - foggy[i * COLORS + color]);
				sum += difference;
				if (difference > worst) {
					worst = difference;
					worstPlace = String.format("%.2f blocks away, where a %d should become %.1f with a fog %.3f thick, but became %d", seen.away,
							this.plain[i * COLORS + color], expected, thick, foggy[i * COLORS + color]);
				}
			}
		}
		LOGGER.info("{} over {} pixels of the ground, {} of them after {} blocks, is off by {} of 255 on average and {} at most, {}", what, pixels,
				farPixels, start, sum / pixels / COLORS, worst, worstPlace);
		ClientGameTestContext.check(pixels > LEAST_PIXELS && farPixels > LEAST_FAR_PIXELS, "there should be ground to see, but only " + pixels + " and "
				+ farPixels + " pixels show it");
		ClientGameTestContext.check(worst <= PRECISION, what + " differs at " + worstPlace);
	}

	private FloatBuffer depths() {
		FloatBuffer depths = BufferUtils.createFloatBuffer(this.width * this.height);
		GL11.glReadPixels(0, 0, this.width, this.height, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, depths);
		return depths;
	}

	/** The colors of the picture, from the bottom left. */
	private int[] draw() {
		EntityRenderer renderer = this.client.entityRenderer;
		int clouds = this.client.gameSettings.clouds;
		boolean isBobbing = this.client.gameSettings.viewBobbing;
		this.client.gameSettings.clouds = 0;
		this.client.gameSettings.viewBobbing = false;
		Internals.set(renderer, EntityRenderer.class, "renderHand", false);
		this.client.thePlayer.rotationYaw = this.yaw;
		this.client.thePlayer.prevRotationYaw = this.yaw;
		this.client.thePlayer.rotationPitch = PITCH;
		this.client.thePlayer.prevRotationPitch = PITCH;
		this.client.getFramebuffer().bindFramebuffer(true);
		renderer.renderWorld(1.0F, System.nanoTime());
		ByteBuffer bytes = BufferUtils.createByteBuffer(this.width * this.height * 4);
		GL11.glReadPixels(0, 0, this.width, this.height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, bytes);
		int[] colors = new int[this.width * this.height * COLORS];
		for (int i = 0; i < colors.length; i++) {
			colors[i] = bytes.get(i / COLORS * 4 + i % COLORS) & BYTE;
		}
		Internals.set(renderer, EntityRenderer.class, "renderHand", true);
		this.client.gameSettings.clouds = clouds;
		this.client.gameSettings.viewBobbing = isBobbing;
		GlStateManager.disableFog();
		return colors;
	}

	private Seen seen(final int pixel, final float depth, final Matrix4f projection) {
		double toCamera = -projection.m32 / (2.0 * depth - 1.0 + projection.m22);
		double x = ((pixel % this.width + 0.5) * 2.0 / this.width - 1.0) * -toCamera / projection.m00;
		double y = ((pixel / this.width + 0.5) * 2.0 / this.height - 1.0) * -toCamera / projection.m11;
		double sin = Math.sin(Math.toRadians(PITCH));
		double cos = Math.cos(Math.toRadians(PITCH));
		// The camera looks down a little, and is a bit in front of the eyes.
		return new Seen(x, y * cos + toCamera * sin, toCamera * cos - y * sin);
	}

	/** A place that a pixel shows, seen from the camera. */
	static final class Seen {
		final double away;
		/** The same without the way up or down. */
		final double flat;
		private final double up;

		private Seen(final double x, final double y, final double z) {
			this.away = Math.sqrt(x * x + y * y + z * z);
			this.flat = Math.sqrt(x * x + z * z);
			this.up = y;
		}
	}

	/** Moves the fog so far away that nothing is in it. */
	public static final class NoFog {
		private static final float NOWHERE = 1.0E6F;

		@SubscribeEvent
		public void onFog(final EntityViewRenderEvent.RenderFogEvent event) {
			GlStateManager.setFogStart(NOWHERE);
			GlStateManager.setFogEnd(NOWHERE * 2.0F);
		}
	}
}
