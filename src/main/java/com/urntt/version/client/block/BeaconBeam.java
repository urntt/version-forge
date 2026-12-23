package com.urntt.version.client.block;

import java.util.List;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;

/** Draws a beacon's beam as {@link com.urntt.version.feature.Features#BEACON_BEAM}'s newer version. */
public final class BeaconBeam {
	/** The corners of the inner beam are this far from its axis, and the sides of the glow. */
	private static final double BEAM = 0.2;
	private static final double GLOW = 0.25;
	/** Beyond this distance, the beam widens with it, and so seems to stay as wide. */
	private static final double FAR = 96.0;
	/** The height of the last segment, whatever the height of the world. */
	private static final int LAST_HEIGHT = 2048;
	private static final float GLOW_ALPHA = 32.0F / 255.0F;
	/** The beam's movement repeats after this many ticks. */
	private static final int CYCLE = 40;
	private static final double TURN = Math.toRadians(2.25);
	private static final double START_TURN = Math.toRadians(-45.0);

	private BeaconBeam() {
	}

	/**
	 * Draws the beam with its texture bound.
	 *
	 * @param x where the beacon's corner is from the camera
	 */
	public static void draw(final TileEntityBeacon beacon, final double x, final double y, final double z, final float partialTicks) {
		List<TileEntityBeacon.BeamSegment> segments = beacon.getBeamSegments();
		double time = Math.floorMod(beacon.getWorld().getTotalWorldTime(), CYCLE) + partialTicks;
		double width = Math.max(1.0, Math.hypot(x + 0.5, z + 0.5) / FAR);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
		GlStateManager.disableFog();
		GlStateManager.disableLighting();
		GlStateManager.disableCull();
		int bottom = 0;
		for (int i = 0; i < segments.size(); i++) {
			TileEntityBeacon.BeamSegment segment = segments.get(i);
			int height = i == segments.size() - 1 ? LAST_HEIGHT : segment.getHeight();
			drawSegment(segment.getColors(), x + 0.5, y + bottom, z + 0.5, height, time, width);
			bottom += segment.getHeight();
		}
		GlStateManager.enableLighting();
		GlStateManager.enableFog();
	}

	private static void drawSegment(final float[] color, final double x, final double y, final double z, final int height, final double time,
			final double width) {
		double low = -1.0 + MathHelper.func_181162_h(-time * 0.2 - MathHelper.floor_double(-time * 0.1));
		double beam = BEAM * width;
		// Counterclockwise from above, as the newer game turns it.
		double turn = time * TURN + START_TURN;
		double sin = Math.sin(turn) * beam;
		double cos = Math.cos(turn) * beam;
		GlStateManager.disableBlend();
		GlStateManager.depthMask(true);
		drawSides(new double[][] {{x + sin, z + cos}, {x + cos, z - sin}, {x - sin, z - cos}, {x - cos, z + sin}}, y, height, color, 1.0F, low,
				low + height * 0.5 / beam);
		double glow = GLOW * width;
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		GlStateManager.depthMask(false);
		drawSides(new double[][] {{x - glow, z - glow}, {x + glow, z - glow}, {x + glow, z + glow}, {x - glow, z + glow}}, y, height, color,
				GLOW_ALPHA, low, low + height);
		GlStateManager.depthMask(true);
	}

	/** The four sides between the {@code corners}, which go around the axis. */
	private static void drawSides(final double[][] corners, final double y, final int height, final float[] color, final float alpha,
			final double low, final double high) {
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer buffer = tessellator.getWorldRenderer();
		buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		for (int side = 0; side < corners.length; side++) {
			double[] first = corners[side];
			double[] second = corners[(side + 1) % corners.length];
			buffer.pos(first[0], y + height, first[1]).tex(1.0, high).color(color[0], color[1], color[2], alpha).endVertex();
			buffer.pos(first[0], y, first[1]).tex(1.0, low).color(color[0], color[1], color[2], alpha).endVertex();
			buffer.pos(second[0], y, second[1]).tex(0.0, low).color(color[0], color[1], color[2], alpha).endVertex();
			buffer.pos(second[0], y + height, second[1]).tex(0.0, high).color(color[0], color[1], color[2], alpha).endVertex();
		}
		tessellator.draw();
	}
}
