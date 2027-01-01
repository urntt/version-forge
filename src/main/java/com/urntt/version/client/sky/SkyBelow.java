package com.urntt.version.client.sky;

import com.urntt.version.feature.Features;
import com.urntt.version.world.WorldHeights;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;

/**
 * {@link Features#SKY_BELOW}: what 26.4.1 draws of the sky below the horizon ({@code SkyRenderer} and its {@code sky_occluder}
 * shader). The color of the fog covers it, together with the sun, the moon, and the stars, and gets thicker over a few degrees.
 */
public final class SkyBelow {
	/** Where the color starts, and from where on nothing is seen through it, in degrees above the horizon. */
	private static final float START = -1.0F;
	private static final float END = -8.0F;
	private static final float START_BELOW_WORLD = 15.0F;
	private static final float END_BELOW_WORLD = 10.0F;
	private static final float START_IN_WATER = 40.0F;
	private static final float END_IN_WATER = 20.0F;
	private static final float DOWN = -90.0F;

	private static final int STEPS = 8;
	private static final int SIDES = 48;
	private static final float DISTANCE = 100.0F;

	private SkyBelow() {
	}

	/** @param color the red, green, and blue of the fog */
	public static void draw(final Entity viewer, final double eyes, final float[] color, final float partialTicks) {
		float start = START;
		float end = END;
		if (eyes < WorldHeights.bottom(viewer.worldObj)) {
			start = START_BELOW_WORLD;
			end = END_BELOW_WORLD;
		} else if (ActiveRenderInfo.getBlockAtEntityViewpoint(viewer.worldObj, viewer, partialTicks).getMaterial() == Material.water) {
			start = START_IN_WATER;
			end = END_IN_WATER;
		}
		GlStateManager.disableTexture2D();
		GlStateManager.disableFog();
		GlStateManager.disableAlpha();
		GlStateManager.disableCull();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		GlStateManager.shadeModel(GL11.GL_SMOOTH);
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer buffer = tessellator.getWorldRenderer();
		buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
		for (int step = 0; step < STEPS; step++) {
			float from = (float) step / STEPS;
			float to = (float) (step + 1) / STEPS;
			ring(buffer, start + (end - start) * from, smooth(from), start + (end - start) * to, smooth(to), color);
		}
		ring(buffer, end, 1.0F, DOWN, 1.0F, color);
		tessellator.draw();
		GlStateManager.shadeModel(GL11.GL_FLAT);
		GlStateManager.disableBlend();
		GlStateManager.enableCull();
		GlStateManager.enableAlpha();
		GlStateManager.enableFog();
		GlStateManager.enableTexture2D();
		GlStateManager.resetColor();
	}

	/** A band around the player, from one height above the horizon to another, both in degrees. */
	private static void ring(final WorldRenderer buffer, final float top, final float topAlpha, final float low, final float lowAlpha,
			final float[] color) {
		for (int side = 0; side < SIDES; side++) {
			corner(buffer, side, top, topAlpha, color);
			corner(buffer, side + 1, top, topAlpha, color);
			corner(buffer, side + 1, low, lowAlpha, color);
			corner(buffer, side, low, lowAlpha, color);
		}
	}

	private static void corner(final WorldRenderer buffer, final int side, final float height, final float alpha, final float[] color) {
		float around = side * 2.0F * (float) Math.PI / SIDES;
		float up = height * (float) Math.PI / 180.0F;
		float wide = MathHelper.cos(up) * DISTANCE;
		buffer.pos(MathHelper.cos(around) * wide, MathHelper.sin(up) * DISTANCE, MathHelper.sin(around) * wide)
				.color(color[0], color[1], color[2], alpha).endVertex();
	}

	/** The smooth step of shaders. */
	private static float smooth(final float part) {
		return part * part * (3.0F - 2.0F * part);
	}
}
