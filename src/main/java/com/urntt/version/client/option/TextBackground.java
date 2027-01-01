package com.urntt.version.client.option;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;

/**
 * How dark what is behind texts is, as in 26.4.1 ({@code Options.getBackgroundColor}, {@code
 * GuiGraphicsExtractor.textWithBackdrop}): {@link NewerOption#TEXT_BACKGROUND} applies to the chat, or also to every other text
 * on the player's screen that has a background, and then also gives one to those that have none.
 */
public final class TextBackground {
	private static final int OPAQUE = 255;
	private static final int ALPHA_SHIFT = 24;
	private static final int PADDING = 2;

	private TextBackground() {
	}

	private static boolean isEverywhere() {
		return NewerOption.TEXT_BACKGROUND_PLACE.value() != NewerOption.TEXT_BACKGROUND_PLACE.defaultValue();
	}

	/** The color of the background of a line in the chat that is {@code vanilla} in 1.8.9, where it is half as strong as the text. */
	public static int ofChat(final int vanilla) {
		int percent = NewerOption.TEXT_BACKGROUND.value();
		int usual = NewerOption.TEXT_BACKGROUND.defaultValue();
		return percent == usual ? vanilla : Math.min((vanilla >>> ALPHA_SHIFT) * percent / usual, OPAQUE) << ALPHA_SHIFT;
	}

	/** The color of the background of a text outside of the chat. */
	public static int of(final int vanilla) {
		return isEverywhere() ? Math.round(NewerOption.TEXT_BACKGROUND.share() * OPAQUE) << ALPHA_SHIFT : vanilla;
	}

	/** How strong the background of a text in the world is. */
	public static float strength(final float vanilla) {
		return isEverywhere() ? NewerOption.TEXT_BACKGROUND.share() : vanilla;
	}

	/** Draws the background of a text that has none in 1.8.9, as see-through as the text. */
	public static void draw(final FontRenderer font, final String text, final int x, final int y, final int color) {
		int alpha = (of(0) >>> ALPHA_SHIFT) * (color >>> ALPHA_SHIFT) / OPAQUE;
		if (alpha > 0) {
			Gui.drawRect(x - PADDING, y - PADDING, x + font.getStringWidth(text) + PADDING, y + font.FONT_HEIGHT + PADDING, alpha << ALPHA_SHIFT);
			GlStateManager.enableBlend();
		}
	}
}
