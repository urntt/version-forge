package com.urntt.version.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.client.option.TextBackground;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import org.lwjgl.opengl.GL11;

/**
 * {@link Features#NAME_TAGS}: names as 26.4.1 draws them ({@code SubmitNodeCollection.submitNameTag}). They are a bit smaller,
 * twice as strong through blocks as vanilla's, never quite dark, and as high above who sneaks as above others. What is seen
 * through blocks comes last and also covers the name where nothing hides it.
 */
public final class NameTags {
	/** Vanilla's size of a pixel, by which it moves the name of who has a score, and the newer one. */
	public static final float OLDER_SCALE = 0.02666667F;
	private static final float SCALE = 0.025F;
	private static final float GAP = 0.5F;
	/** How high players who sneak are in 26.4.1, also where the server follows vanilla. */
	private static final float SNEAKING_HEIGHT = 1.5F;
	private static final int STRONG = 0xFFFFFFFF;
	private static final int THROUGH_BLOCKS = 0x7FFFFFFF;
	private static final float BACKGROUND = 0.25F;
	private static final float LINE = 9.0F;
	/** The name that has ears above it, and how much higher it is therefore. */
	private static final String WITH_EARS = "deadmau5";
	private static final float ABOVE_EARS = -10.0F;
	/** The light of a source of 2, which the name has at least. */
	private static final float LEAST_LIGHT = 32.0F;

	private NameTags() {
	}

	public static boolean areNewer() {
		return VersionRules.client(Features.NAME_TAGS) == GameVersion.V26_4_1;
	}

	public static float scale(final float vanilla) {
		return areNewer() ? SCALE : vanilla;
	}

	/** Draws a name above an entity whose feet are at the place. */
	public static void draw(final FontRenderer font, final RenderManager manager, final Entity entity, final String name, final double x, final double y,
			final double z) {
		boolean isSneaking = entity.isSneaking();
		float height = isSneaking && entity instanceof EntityPlayer ? Math.min(entity.height, SNEAKING_HEIGHT) : entity.height;
		float left = -font.getStringWidth(name) / 2.0F;
		float top = WITH_EARS.equals(name) ? ABOVE_EARS : 0.0F;
		GlStateManager.pushMatrix();
		GlStateManager.translate((float) x, (float) y + height + GAP, (float) z);
		GL11.glNormal3f(0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(-manager.playerViewY, 0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(manager.playerViewX, 1.0F, 0.0F, 0.0F);
		GlStateManager.scale(-SCALE, -SCALE, SCALE);
		GlStateManager.disableLighting();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		if (isSneaking) {
			drawWithBackground(font, name, left, top);
		} else {
			drawFront(font, name, left, top);
			drawThroughBlocks(font, name, left, top);
		}
		GlStateManager.enableLighting();
		GlStateManager.disableBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.popMatrix();
	}

	private static void drawFront(final FontRenderer font, final String name, final float left, final float top) {
		float blockLight = OpenGlHelper.lastBrightnessX;
		float skyLight = OpenGlHelper.lastBrightnessY;
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, Math.max(blockLight, LEAST_LIGHT), Math.max(skyLight, LEAST_LIGHT));
		font.drawString(name, left, top, STRONG, false);
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, blockLight, skyLight);
	}

	/** Neither light nor fog change this part. */
	private static void drawThroughBlocks(final FontRenderer font, final String name, final float left, final float top) {
		boolean hasFog = GL11.glIsEnabled(GL11.GL_FOG);
		GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
		boolean hasLight = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
		GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
		Minecraft client = Minecraft.getMinecraft();
		if (hasFog) {
			GlStateManager.disableFog();
		}
		if (hasLight) {
			client.entityRenderer.disableLightmap();
		}
		GlStateManager.disableDepth();
		GlStateManager.depthMask(false);
		drawWithBackground(font, name, left, top);
		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		if (hasLight) {
			client.entityRenderer.enableLightmap();
		}
		if (hasFog) {
			GlStateManager.enableFog();
		}
	}

	private static void drawWithBackground(final FontRenderer font, final String name, final float left, final float top) {
		double right = left + font.getStringWidth(name);
		float background = TextBackground.strength(BACKGROUND);
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer renderer = tessellator.getWorldRenderer();
		GlStateManager.disableTexture2D();
		renderer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
		renderer.pos(left - 1.0, top - 1.0, 0.0).color(0.0F, 0.0F, 0.0F, background).endVertex();
		renderer.pos(left - 1.0, top + LINE, 0.0).color(0.0F, 0.0F, 0.0F, background).endVertex();
		renderer.pos(right, top + LINE, 0.0).color(0.0F, 0.0F, 0.0F, background).endVertex();
		renderer.pos(right, top - 1.0, 0.0).color(0.0F, 0.0F, 0.0F, background).endVertex();
		tessellator.draw();
		GlStateManager.enableTexture2D();
		font.drawString(name, left, top, THROUGH_BLOCKS, false);
	}
}
