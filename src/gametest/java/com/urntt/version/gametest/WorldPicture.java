package com.urntt.version.gametest;

import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** A picture of the world as the player sees it, without the hand and whatever moves with each step. */
final class WorldPicture {
	/** How many numbers a pixel has: red, green, and blue, from 0 to 255. */
	static final int COLORS = 3;
	private static final int BYTE = 0xFF;

	private WorldPicture() {
	}

	/** The colors of the picture, from the bottom left. */
	static int[] draw(final Minecraft client, final float yaw, final float pitch) {
		EntityRenderer renderer = client.entityRenderer;
		boolean isBobbing = client.gameSettings.viewBobbing;
		client.gameSettings.viewBobbing = false;
		Internals.set(renderer, EntityRenderer.class, "renderHand", false);
		client.thePlayer.rotationYaw = yaw;
		client.thePlayer.prevRotationYaw = yaw;
		client.thePlayer.rotationPitch = pitch;
		client.thePlayer.prevRotationPitch = pitch;
		client.getFramebuffer().bindFramebuffer(true);
		renderer.renderWorld(1.0F, System.nanoTime());
		ByteBuffer bytes = BufferUtils.createByteBuffer(client.displayWidth * client.displayHeight * 4);
		GL11.glReadPixels(0, 0, client.displayWidth, client.displayHeight, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, bytes);
		int[] colors = new int[client.displayWidth * client.displayHeight * COLORS];
		for (int i = 0; i < colors.length; i++) {
			colors[i] = bytes.get(i / COLORS * 4 + i % COLORS) & BYTE;
		}
		Internals.set(renderer, EntityRenderer.class, "renderHand", true);
		client.gameSettings.viewBobbing = isBobbing;
		GlStateManager.disableFog();
		return colors;
	}
}
