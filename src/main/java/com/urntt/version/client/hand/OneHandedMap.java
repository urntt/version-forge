package com.urntt.version.client.hand;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.MapData;
import org.lwjgl.opengl.GL11;

/**
 * A map that leaves one hand to something else is held up at the side
 * ({@code FirstPersonHandsAndItemsRenderer.submitOneHandedMap}).
 */
public final class OneHandedMap {
	private static final ResourceLocation BACKGROUND = new ResourceLocation("textures/map/map_background.png");
	private static final float PI = (float) Math.PI;
	private static final double NEAR_EDGE = -7.0;
	private static final double FAR_EDGE = 135.0;

	private OneHandedMap() {
	}

	/**
	 * Draws the map and the arm that holds it.
	 *
	 * @param drawArm draws the arm, or is {@code null} for an invisible player
	 */
	public static void draw(final ItemStack map, final float lowered, final float swing, final Runnable drawArm) {
		float side = DrawnHand.isLeft() ? -1.0F : 1.0F;
		if (drawArm != null) {
			GlStateManager.pushMatrix();
			GlStateManager.scale(side, 1.0F, 1.0F);
			GlStateManager.translate(0.125F, -0.125F, 0.0F);
			GlStateManager.rotate(10.0F, 0.0F, 0.0F, 1.0F);
			drawArm.run();
			GlStateManager.popMatrix();
		}
		GlStateManager.pushMatrix();
		GlStateManager.translate(side * (0.125F + 0.51F), -0.125F - 0.08F - lowered * 1.2F, -0.75F);
		float root = MathHelper.sqrt_float(swing);
		float reach = MathHelper.sin(root * PI);
		GlStateManager.translate(side * -0.5F * reach, 0.4F * MathHelper.sin(root * PI * 2.0F) - 0.3F * reach, -0.3F * MathHelper.sin(swing * PI));
		GlStateManager.rotate(reach * -45.0F, 1.0F, 0.0F, 0.0F);
		GlStateManager.rotate(side * reach * -30.0F, 0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
		GlStateManager.scale(0.38F, 0.38F, 0.38F);
		GlStateManager.translate(-0.5F, -0.5F, 0.0F);
		GlStateManager.scale(0.0078125F, 0.0078125F, 0.0078125F);
		drawMap(map);
		GlStateManager.popMatrix();
	}

	private static void drawMap(final ItemStack map) {
		Minecraft client = Minecraft.getMinecraft();
		client.getTextureManager().bindTexture(BACKGROUND);
		GL11.glNormal3f(0.0F, 0.0F, -1.0F);
		WorldRenderer buffer = Tessellator.getInstance().getWorldRenderer();
		buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
		buffer.pos(NEAR_EDGE, FAR_EDGE, 0.0).tex(0.0, 1.0).endVertex();
		buffer.pos(FAR_EDGE, FAR_EDGE, 0.0).tex(1.0, 1.0).endVertex();
		buffer.pos(FAR_EDGE, NEAR_EDGE, 0.0).tex(1.0, 0.0).endVertex();
		buffer.pos(NEAR_EDGE, NEAR_EDGE, 0.0).tex(0.0, 0.0).endVertex();
		Tessellator.getInstance().draw();
		MapData data = Items.filled_map.getMapData(map, client.theWorld);
		if (data != null) {
			client.entityRenderer.getMapItemRenderer().renderMap(data, false);
		}
	}
}
