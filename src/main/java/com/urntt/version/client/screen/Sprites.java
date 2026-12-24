package com.urntt.version.client.screen;

import com.urntt.version.VersionMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;

/** Draws the newer game's pictures for screens. */
public final class Sprites {
	private static final int WHITE = 0xFFFFFF;

	private Sprites() {
	}

	/** Draws a picture under {@code textures/gui/sprites/} in its own size. */
	public static void draw(final String name, final int x, final int y, final int width, final int height) {
		drawPart(name, x, y, 0, 0, width, height, width, height);
	}

	/** Draws a picture in its own size, whose white parts get {@code color}. */
	public static void draw(final String name, final int x, final int y, final int width, final int height, final int color) {
		drawPart(name, x, y, 0, 0, width, height, width, height, color);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	/** Draws the part of a picture that starts at {@code u} and {@code v}. */
	public static void drawPart(final String name, final int x, final int y, final int u, final int v, final int width, final int height,
			final int wholeWidth, final int wholeHeight) {
		drawPart(name, x, y, u, v, width, height, wholeWidth, wholeHeight, WHITE);
	}

	private static void drawPart(final String name, final int x, final int y, final int u, final int v, final int width, final int height,
			final int wholeWidth, final int wholeHeight, final int color) {
		GlStateManager.color((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 1.0F);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		Minecraft.getMinecraft().getTextureManager().bindTexture(new ResourceLocation(VersionMod.MOD_ID, "textures/gui/sprites/" + name + ".png"));
		Gui.drawModalRectWithCustomSizedTexture(x, y, u, v, width, height, wholeWidth, wholeHeight);
	}
}
