package com.urntt.version.client.hud;

import com.urntt.version.client.option.NewerOption;

/** How far the lines of the chat are apart, as in 26.4.1 ({@code ChatComponent}). */
public final class ChatLines {
	private static final double HEIGHT = 9.0;
	private static final double TEXT_HEIGHT = 8.0;
	private static final double SHIFT = 4.0;

	private ChatLines() {
	}

	/** The height of a line, 9 in 1.8.9. */
	public static int height() {
		return (int) (HEIGHT * (NewerOption.CHAT_LINE_SPACING.share() + 1.0));
	}

	/** How far the top of the text is above the end of its line, 8 in 1.8.9. */
	public static int textTop() {
		double spacing = NewerOption.CHAT_LINE_SPACING.share();
		return (int) Math.round(TEXT_HEIGHT * (spacing + 1.0) - SHIFT * spacing);
	}

	/** What stands for the height of the font where 1.8.9 computes with it, which takes one pixel more for each line of its scroll bar. */
	public static int fontHeight(final int vanilla) {
		return NewerOption.CHAT_LINE_SPACING.value() == 0 ? vanilla : height() - 1;
	}
}
