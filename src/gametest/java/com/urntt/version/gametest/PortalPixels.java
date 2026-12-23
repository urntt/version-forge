package com.urntt.version.gametest;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.tileentity.TileEntityEndPortal;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.Project;

/** Compares an end portal's surface on the screen with what the newer game's shader works out for each pixel. */
final class PortalPixels {
	private static final int SIZE = 128;
	private static final int COLORS = 3;
	private static final int BYTE = 0xFF;
	private static final float VIEW = 70.0F;
	/** How far the camera is from the surface that fills its view. */
	private static final double DISTANCE = 0.3;
	private static final int LAYERS = 15;
	private static final double DAY = 24000.0;
	/** The colors in the newer game's shader. */
	private static final double[][] LAYER_COLORS = {{0.022087, 0.098399, 0.110818}, {0.011892, 0.095924, 0.089485},
			{0.027636, 0.101689, 0.100326}, {0.046564, 0.109883, 0.114838}, {0.064901, 0.117696, 0.097189},
			{0.063761, 0.086895, 0.123646}, {0.084817, 0.111994, 0.166380}, {0.097489, 0.154120, 0.091064},
			{0.106152, 0.131144, 0.195191}, {0.097721, 0.110188, 0.187229}, {0.133516, 0.138278, 0.148582},
			{0.070006, 0.243332, 0.235792}, {0.196766, 0.142899, 0.214696}, {0.047281, 0.315338, 0.321970},
			{0.204675, 0.390010, 0.302066}};

	private final Minecraft client;
	private final BufferedImage sky;
	private final BufferedImage portal;

	PortalPixels(final Minecraft client) {
		this.client = client;
		this.sky = this.read("textures/environment/end_sky.png");
		this.portal = this.read("textures/entity/end_portal.png");
	}

	private BufferedImage read(final String texture) {
		try {
			return ImageIO.read(this.client.getResourceManager().getResource(new ResourceLocation(texture)).getInputStream());
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	/**
	 * Draws a portal that fills the view, from above or from below, and returns how far its colors are from the newer
	 * game's on average, of 255, and the greatest share of pixels that are more than {@code much} away.
	 */
	double[] differences(final TileEntityEndPortal block, final boolean isFromAbove, final float partialTicks, final int much) {
		double time = Math.floorMod(block.getWorld().getTotalWorldTime(), (long) DAY) + (double) partialTicks;
		int[] drawn = this.draw(block, isFromAbove, partialTicks);
		double sum = 0.0;
		int far = 0;
		for (int y = 0; y < SIZE; y++) {
			for (int x = 0; x < SIZE; x++) {
				double[] expected = this.expected((x + 0.5) / SIZE, (y + 0.5) / SIZE, time / DAY);
				boolean isFar = false;
				for (int color = 0; color < COLORS; color++) {
					double difference = Math.abs(drawn[(y * SIZE + x) * COLORS + color] - Math.min(1.0, expected[color]) * BYTE);
					sum += difference;
					isFar |= difference > much;
				}
				far += isFar ? 1 : 0;
			}
		}
		return new double[] {sum / (SIZE * SIZE * COLORS), (double) far / (SIZE * SIZE)};
	}

	/** The newer game's shader, for the point {@code x} and {@code y} of the screen, from 0 to 1 from the left and the bottom. */
	private double[] expected(final double x, final double y, final double time) {
		double[] color = new double[COLORS];
		add(color, this.sky, x, y, LAYER_COLORS[0]);
		for (int layer = 1; layer <= LAYERS; layer++) {
			double angle = Math.toRadians((layer * layer * 4321.0 + layer * 9.0) * 2.0);
			double scale = (4.5 - layer / 4.0) * 2.0;
			double turnedX = (x * Math.cos(angle) - y * Math.sin(angle)) * scale;
			double turnedY = (x * Math.sin(angle) + y * Math.cos(angle)) * scale;
			add(color, this.portal, (turnedX + 17.0 / layer) * 0.5 + 0.25, (turnedY + (2.0 + layer / 1.5) * time * 1.5) * 0.5 + 0.25,
					LAYER_COLORS[layer - 1]);
		}
		return color;
	}

	private static void add(final double[] sum, final BufferedImage texture, final double x, final double y, final double[] color) {
		int rgb = texture.getRGB((int) ((x - Math.floor(x)) * texture.getWidth()), (int) ((y - Math.floor(y)) * texture.getHeight()));
		for (int i = 0; i < COLORS; i++) {
			sum[i] += (rgb >> 8 * (COLORS - 1 - i) & BYTE) / (double) BYTE * color[i];
		}
	}

	/** The color of a portal that is deep in fog of this color: how it is drawn, of 255. */
	int[] inFog(final TileEntityEndPortal block, final float red, final float green, final float blue) {
		GlStateManager.enableFog();
		GlStateManager.setFog(GL11.GL_LINEAR);
		GlStateManager.setFogStart(0.0F);
		GlStateManager.setFogEnd(1.0E-3F);
		FloatBuffer color = GLAllocation.createDirectFloatBuffer(16);
		color.put(red).put(green).put(blue).put(1.0F).flip();
		GL11.glFog(GL11.GL_FOG_COLOR, color);
		int[] drawn = this.draw(block, true, 0.0F);
		GlStateManager.disableFog();
		int middle = (SIZE / 2 * SIZE + SIZE / 2) * COLORS;
		return new int[] {drawn[middle], drawn[middle + 1], drawn[middle + 2]};
	}

	private int[] draw(final TileEntityEndPortal block, final boolean isFromAbove, final float partialTicks) {
		Framebuffer target = new Framebuffer(SIZE, SIZE, true);
		target.framebufferClear();
		target.bindFramebuffer(true);
		GlStateManager.matrixMode(GL11.GL_PROJECTION);
		GlStateManager.pushMatrix();
		GlStateManager.loadIdentity();
		Project.gluPerspective(VIEW, 1.0F, 0.05F, 100.0F);
		GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		GlStateManager.pushMatrix();
		GlStateManager.loadIdentity();
		GlStateManager.rotate(isFromAbove ? 90.0F : -90.0F, 1.0F, 0.0F, 0.0F);
		GlStateManager.enableDepth();
		GlStateManager.depthMask(true);
		GlStateManager.enableCull();
		GlStateManager.enableTexture2D();
		TileEntityRendererDispatcher.instance.getSpecialRenderer(block).renderTileEntityAt(block, -0.5,
				isFromAbove ? -0.75 - DISTANCE : -0.375 + DISTANCE, -0.5, partialTicks, -1);
		GlStateManager.disableLighting();
		ByteBuffer pixels = GLAllocation.createDirectByteBuffer(SIZE * SIZE * COLORS);
		GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
		GL11.glReadPixels(0, 0, SIZE, SIZE, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, pixels);
		GlStateManager.popMatrix();
		GlStateManager.matrixMode(GL11.GL_PROJECTION);
		GlStateManager.popMatrix();
		GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		target.deleteFramebuffer();
		this.client.getFramebuffer().bindFramebuffer(true);
		int[] colors = new int[SIZE * SIZE * COLORS];
		for (int i = 0; i < colors.length; i++) {
			colors[i] = pixels.get(i) & BYTE;
		}
		return colors;
	}
}
