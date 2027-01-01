package com.urntt.version.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.EnumChatFormatting;

/** Records the texts that the game writes. */
public final class DrawnTexts {
	private static List<DrawnText> recorded;

	private DrawnTexts() {
	}

	/** What {@code draw} writes, in its order. */
	static List<DrawnText> of(final Runnable draw) {
		recorded = new ArrayList<>();
		try {
			draw.run();
			return recorded;
		} finally {
			recorded = null;
		}
	}

	public static void record(final String text, final float x, final float y, final int color, final boolean hasShadow) {
		if (recorded != null) {
			recorded.add(new DrawnText(text, x, y, color, hasShadow));
		}
	}

	/** A text without its formatting, where it starts. */
	static final class DrawnText {
		private static final int ALPHA_SHIFT = 24;

		final String text;
		/** The same with its formatting. */
		final String formatted;
		final float x;
		final float y;
		final int color;
		/** How strong the color is, which vanilla takes for 255 if it is hardly there. */
		final int alpha;
		final boolean hasShadow;
		final GlState state = new GlState();
		/** How often something else was drawn before, if {@link DrawnVertices} notes that. */
		final int batchesBefore = DrawnVertices.batchCount();

		private DrawnText(final String text, final float x, final float y, final int color, final boolean hasShadow) {
			this.text = EnumChatFormatting.getTextWithoutFormattingCodes(text);
			this.formatted = text;
			this.x = x;
			this.y = y;
			this.color = color & 0xFFFFFF;
			this.alpha = color >>> ALPHA_SHIFT;
			this.hasShadow = hasShadow;
		}

		@Override
		public String toString() {
			return String.format("%s at %.0f, %.0f in %06x", this.text, this.x, this.y, this.color);
		}
	}
}
