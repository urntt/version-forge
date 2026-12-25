package com.urntt.version.client.debug;

import com.urntt.version.world.WorldHeights;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

/** The borders of the chunk the camera is in and of its neighbors, as 26.4.1 draws them ({@code ChunkBorderRenderer}). */
final class ChunkBorders {
	private static final float THICK = 4.0F;
	private static final float THIN = 1.0F;
	private static final int SIZE = 16;
	/** The thin lines are two blocks apart, and every second one has the other color. */
	private static final int STEP = 2;
	private static final int NEIGHBORS = 0x80FF0000;
	private static final int YELLOW = 0xFFFFFF00;
	private static final int CYAN = 0xFF009B9B;
	private static final int BLUE = 0xFF4040FF;
	private static final int BYTE = 0xFF;

	private final WorldRenderer buffer = Tessellator.getInstance().getWorldRenderer();

	private final int bottom;
	private final int top;

	private ChunkBorders(final World world) {
		this.bottom = WorldHeights.bottom(world);
		this.top = WorldHeights.top(world);
	}

	/** Draws the borders after the world. */
	static void draw(final Entity camera, final float partialTicks) {
		BlockPos pos = new BlockPos(camera);
		int x = pos.getX() & -SIZE;
		int y = pos.getY() & -SIZE;
		int z = pos.getZ() & -SIZE;
		GlStateManager.pushMatrix();
		GlStateManager.translate(x - (camera.lastTickPosX + (camera.posX - camera.lastTickPosX) * partialTicks),
				-(camera.lastTickPosY + (camera.posY - camera.lastTickPosY) * partialTicks),
				z - (camera.lastTickPosZ + (camera.posZ - camera.lastTickPosZ) * partialTicks));
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		new ChunkBorders(camera.worldObj).drawLines(y);
		GL11.glLineWidth(1.0F);
		GlStateManager.disableBlend();
		GlStateManager.enableTexture2D();
		GlStateManager.popMatrix();
	}

	private void drawLines(final int sectionY) {
		this.begin();
		for (int x = -SIZE; x <= 2 * SIZE; x += SIZE) {
			for (int z = -SIZE; z <= 2 * SIZE; z += SIZE) {
				this.pillar(x, z, NEIGHBORS);
			}
		}
		for (int x = 0; x <= SIZE; x += SIZE) {
			for (int z = 0; z <= SIZE; z += SIZE) {
				this.pillar(x, z, BLUE);
			}
		}
		for (int y = this.bottom; y <= this.top; y += SIZE) {
			this.ring(y, BLUE);
		}
		end(THICK);

		this.begin();
		for (int i = STEP; i < SIZE; i += STEP) {
			int color = i % (2 * STEP) == 0 ? CYAN : YELLOW;
			this.pillar(i, 0, color);
			this.pillar(i, SIZE, color);
			this.pillar(0, i, color);
			this.pillar(SIZE, i, color);
		}
		for (int y = this.bottom; y <= this.top; y += STEP) {
			this.ring(y, y % (SIZE / 2) == 0 ? CYAN : YELLOW);
		}
		end(THIN);

		// The section the camera is in shows through everything.
		GlStateManager.disableDepth();
		this.begin();
		this.ring(sectionY, BLUE);
		this.ring(sectionY + SIZE, BLUE);
		for (int x = 0; x <= SIZE; x += SIZE) {
			for (int z = 0; z <= SIZE; z += SIZE) {
				this.line(x, sectionY, z, x, sectionY + SIZE, z, BLUE);
			}
		}
		end(THIN);
		GlStateManager.enableDepth();
	}

	private void begin() {
		this.buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
	}

	private static void end(final float width) {
		GL11.glLineWidth(width);
		Tessellator.getInstance().draw();
	}

	/** From the bottom of the world to its top. */
	private void pillar(final int x, final int z, final int color) {
		this.line(x, this.bottom, z, x, this.top, z, color);
	}

	/** Around the chunk. */
	private void ring(final int y, final int color) {
		this.line(0, y, 0, 0, y, SIZE, color);
		this.line(0, y, SIZE, SIZE, y, SIZE, color);
		this.line(SIZE, y, SIZE, SIZE, y, 0, color);
		this.line(SIZE, y, 0, 0, y, 0, color);
	}

	private void line(final int startX, final int startY, final int startZ, final int endX, final int endY, final int endZ, final int color) {
		this.vertex(startX, startY, startZ, color);
		this.vertex(endX, endY, endZ, color);
	}

	private void vertex(final int x, final int y, final int z, final int color) {
		this.buffer.pos(x, y, z).color(color >> 16 & BYTE, color >> 8 & BYTE, color & BYTE, color >>> 24).endVertex();
	}
}
