package com.urntt.version.client.screen;

import com.urntt.version.VersionMod;
import java.util.ArrayList;
import java.util.List;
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

	/** Draws one of {@code frames} square pictures that are below each other, whose white parts get {@code color}. */
	public static void drawFrame(final String name, final int x, final int y, final int size, final int frame, final int frames, final int color) {
		drawPart(name, x, y, 0, frame * size, size, size, size, frames * size, color);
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

	/**
	 * Draws a part of a box of any size: the edge of the picture, which is {@code border} wide, stays as it is, and what is
	 * between repeats.
	 *
	 * @param u where the part starts in the box
	 */
	public static void drawBox(final String name, final int x, final int y, final int u, final int width, final int height, final int boxWidth,
			final int wholeWidth, final int wholeHeight, final int border) {
		for (int[] column : pieces(boxWidth, wholeWidth, border)) {
			int from = Math.max(column[0], u);
			int to = Math.min(column[0] + column[2], u + width);
			for (int[] row : from < to ? pieces(height, wholeHeight, border) : new ArrayList<int[]>()) {
				drawPart(name, x + from - u, y + row[0], column[1] + from - column[0], row[1], to - from, row[2], wholeWidth, wholeHeight);
			}
		}
	}

	/** Where along a side each piece of the picture goes, where it is in the picture, and how long it is. */
	static List<int[]> pieces(final int length, final int whole, final int border) {
		List<int[]> pieces = new ArrayList<>();
		if (length == whole) {
			pieces.add(new int[] {0, 0, length});
			return pieces;
		}
		int edge = Math.min(border, length / 2);
		pieces.add(new int[] {0, 0, edge});
		int middle = whole - 2 * border;
		for (int place = edge; place < length - edge; place += middle) {
			pieces.add(new int[] {place, border, Math.min(middle, length - edge - place)});
		}
		pieces.add(new int[] {length - edge, whole - edge, edge});
		return pieces;
	}
}
