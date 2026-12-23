package com.urntt.version.client.block;

import com.urntt.version.block.BlockShape;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

/** Draws the outline of a {@link BlockShape}: the edges of the whole shape, not of each of its boxes. */
public final class BlockOutline {
	/** How far vanilla keeps the outline away from a block. */
	private static final double MARGIN = 0.002F;

	private BlockOutline() {
	}

	/** With the block's corner at {@code x}, {@code y}, and {@code z} from the camera, and vanilla's color and line width. */
	public static void draw(final BlockShape shape, final double x, final double y, final double z) {
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer buffer = tessellator.getWorldRenderer();
		buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION);
		for (double[] edge : shape.edges(MARGIN)) {
			buffer.pos(x + edge[0], y + edge[1], z + edge[2]).endVertex();
			buffer.pos(x + edge[3], y + edge[4], z + edge[5]).endVertex();
		}
		tessellator.draw();
	}
}
