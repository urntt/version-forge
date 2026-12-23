package com.urntt.version.client.block;

import java.nio.FloatBuffer;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

/**
 * Draws an end portal's surface as {@link com.urntt.version.feature.Features#END_PORTAL}'s newer version, which adds up
 * its layers in a shader. Here, every layer is drawn on its own and added to those before it, as 1.8.9 does with its own:
 * OpenGL works out where on the screen each point is, and takes the layer's texture from there.
 */
public final class EndPortalSurface {
	private static final double TOP = 0.75;
	private static final double BOTTOM = 0.375;
	/** The layers of the portal's texture, on the sky. */
	private static final int LAYERS = 15;
	private static final long DAY = 24000L;
	/** The colors come from the same numbers as 1.8.9's, and are brighter. */
	private static final long COLOR_SEED = 31100L;
	private static final float SKY_BRIGHTNESS = 0.15F;
	private static final float[][] COLORS = colors();
	private static final int MATRIX = 16;
	private static final FloatBuffer BUFFER = GLAllocation.createDirectFloatBuffer(MATRIX);
	private static final FloatBuffer FOG_COLOR = GLAllocation.createDirectFloatBuffer(MATRIX);

	private EndPortalSurface() {
	}

	private static float[][] colors() {
		Random random = new Random(COLOR_SEED);
		float[][] colors = new float[LAYERS + 1][];
		for (int i = 0; i < colors.length; i++) {
			float brightness = i == 0 ? SKY_BRIGHTNESS : 2.0F / (LAYERS + 3 - i);
			colors[i] = new float[] {(random.nextFloat() * 0.5F + 0.1F) * brightness, (random.nextFloat() * 0.5F + 0.4F) * brightness,
					(random.nextFloat() * 0.5F + 0.5F) * brightness};
		}
		return colors;
	}

	/** Draws the top and the bottom of a block of the portal, whose corner is at {@code x}, {@code y}, and {@code z} from the camera. */
	public static void draw(final World world, final ResourceLocation sky, final ResourceLocation portal, final double x, final double y,
			final double z, final float partialTicks) {
		float time = (Math.floorMod(world.getTotalWorldTime(), DAY) + partialTicks) / DAY;
		GlStateManager.disableLighting();
		projectFromScreen();
		drawLayer(0, sky, x, y, z);
		GlStateManager.enableBlend();
		GlStateManager.blendFunc(GL11.GL_ONE, GL11.GL_ONE);
		// Fog hides the sum of the layers, so its color must only be added once.
		FOG_COLOR.clear();
		GL11.glGetFloat(GL11.GL_FOG_COLOR, FOG_COLOR);
		GL11.glFog(GL11.GL_FOG_COLOR, buffer(0.0F, 0.0F, 0.0F, 1.0F));
		for (int layer = 1; layer <= LAYERS; layer++) {
			GlStateManager.matrixMode(GL11.GL_TEXTURE);
			GlStateManager.pushMatrix();
			GlStateManager.loadIdentity();
			place(layer, time);
			GlStateManager.matrixMode(GL11.GL_MODELVIEW);
			drawLayer(layer - 1, portal, x, y, z);
			GlStateManager.matrixMode(GL11.GL_TEXTURE);
			GlStateManager.popMatrix();
			GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		}
		GL11.glFog(GL11.GL_FOG_COLOR, FOG_COLOR);
		GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		GlStateManager.disableBlend();
		for (GlStateManager.TexGen coordinate : GlStateManager.TexGen.values()) {
			GlStateManager.disableTexGenCoord(coordinate);
		}
		GlStateManager.enableLighting();
	}

	/** Turns, scales, and moves the texture of a layer on the screen. */
	private static void place(final int layer, final float time) {
		GlStateManager.translate(0.25F, 0.25F, 0.0F);
		GlStateManager.scale(0.5F, 0.5F, 1.0F);
		GlStateManager.translate(17.0F / layer, (2.0F + layer / 1.5F) * time * 1.5F, 0.0F);
		GlStateManager.rotate((layer * layer * 4321 + layer * 9) * 2.0F % 360.0F, 0.0F, 0.0F, 1.0F);
		float scale = (4.5F - layer / 4.0F) * 2.0F;
		GlStateManager.scale(scale, scale, 1.0F);
	}

	/**
	 * Makes OpenGL take texture coordinates from where on the screen a point is, from 0 at the left and the bottom to 1:
	 * half the sum of a row of the projection and its last row, over the last row.
	 */
	private static void projectFromScreen() {
		BUFFER.clear();
		GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, BUFFER);
		float[] projection = new float[MATRIX];
		BUFFER.get(projection);
		float[][] rows = new float[4][4];
		for (int row = 0; row < rows.length; row++) {
			for (int column = 0; column < rows.length; column++) {
				rows[row][column] = projection[column * rows.length + row];
			}
		}
		float[] last = rows[3];
		// The planes are given from the camera, before the block is placed.
		GlStateManager.pushMatrix();
		GlStateManager.loadIdentity();
		plane(GlStateManager.TexGen.S, half(rows[0], last));
		plane(GlStateManager.TexGen.T, half(rows[1], last));
		plane(GlStateManager.TexGen.R, rows[2]);
		plane(GlStateManager.TexGen.Q, last);
		GlStateManager.popMatrix();
	}

	private static float[] half(final float[] first, final float[] second) {
		float[] half = new float[first.length];
		for (int i = 0; i < half.length; i++) {
			half[i] = (first[i] + second[i]) / 2.0F;
		}
		return half;
	}

	private static void plane(final GlStateManager.TexGen coordinate, final float[] plane) {
		GlStateManager.texGen(coordinate, GL11.GL_EYE_LINEAR);
		GlStateManager.texGen(coordinate, GL11.GL_EYE_PLANE, buffer(plane));
		GlStateManager.enableTexGenCoord(coordinate);
	}

	private static FloatBuffer buffer(final float... values) {
		BUFFER.clear();
		BUFFER.put(values);
		BUFFER.flip();
		return BUFFER;
	}

	private static void drawLayer(final int color, final ResourceLocation texture, final double x, final double y, final double z) {
		Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
		float[] rgb = COLORS[color];
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer buffer = tessellator.getWorldRenderer();
		buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
		buffer.pos(x, y + TOP, z).color(rgb[0], rgb[1], rgb[2], 1.0F).endVertex();
		buffer.pos(x, y + TOP, z + 1.0).color(rgb[0], rgb[1], rgb[2], 1.0F).endVertex();
		buffer.pos(x + 1.0, y + TOP, z + 1.0).color(rgb[0], rgb[1], rgb[2], 1.0F).endVertex();
		buffer.pos(x + 1.0, y + TOP, z).color(rgb[0], rgb[1], rgb[2], 1.0F).endVertex();
		buffer.pos(x, y + BOTTOM, z).color(rgb[0], rgb[1], rgb[2], 1.0F).endVertex();
		buffer.pos(x + 1.0, y + BOTTOM, z).color(rgb[0], rgb[1], rgb[2], 1.0F).endVertex();
		buffer.pos(x + 1.0, y + BOTTOM, z + 1.0).color(rgb[0], rgb[1], rgb[2], 1.0F).endVertex();
		buffer.pos(x, y + BOTTOM, z + 1.0).color(rgb[0], rgb[1], rgb[2], 1.0F).endVertex();
		tessellator.draw();
	}
}
