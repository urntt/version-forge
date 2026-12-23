package com.urntt.version.client.option;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** The green light at the edges of the screen that shows nausea where {@link NewerOption#DISTORTION} weakens it. */
public final class NauseaOverlay {
	private static final ResourceLocation TEXTURE = new ResourceLocation("version", "textures/misc/nausea.png");
	private static final float RED = 0.2F;
	private static final float GREEN = 0.4F;
	private static final float BLUE = 0.2F;

	private NauseaOverlay() {
	}

	/** Called for a player who has nausea, whose effect 1.8.9 counts together with that of portals. */
	public static void draw(final Minecraft minecraft, final EntityPlayerSP player, final ScaledResolution screen, final float partialTicks) {
		float nausea = player.prevTimeInPortal + (player.timeInPortal - player.prevTimeInPortal) * partialTicks;
		float strength = nausea * (1.0F - NewerOption.DISTORTION.share());
		if (strength <= 0.0F) {
			return;
		}
		// The weaker, the further its edges are outside the screen.
		float size = 2.0F - strength;
		int width = screen.getScaledWidth();
		int height = screen.getScaledHeight();
		GlStateManager.disableDepth();
		GlStateManager.depthMask(false);
		GlStateManager.disableAlpha();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ONE);
		GlStateManager.color(RED * strength, GREEN * strength, BLUE * strength, 1.0F);
		minecraft.getTextureManager().bindTexture(TEXTURE);
		GlStateManager.pushMatrix();
		GlStateManager.translate(width / 2.0F, height / 2.0F, 0.0F);
		GlStateManager.scale(size, size, 1.0F);
		GlStateManager.translate(-width / 2.0F, -height / 2.0F, 0.0F);
		Gui.drawModalRectWithCustomSizedTexture(0, 0, 0.0F, 0.0F, width, height, width, height);
		GlStateManager.popMatrix();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.enableAlpha();
		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
	}
}
