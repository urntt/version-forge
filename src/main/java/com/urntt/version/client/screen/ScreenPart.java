package com.urntt.version.client.screen;

import java.io.IOException;

/** Something that the mod adds to a screen of the game, see {@link ScreenParts}. */
interface ScreenPart {
	/** Draws the part over the world, and under everything of the screen itself. */
	void draw(int mouseX, int mouseY);

	/** Draws what belongs over the screen, such as the description of what the mouse points at. */
	default void drawTooltip(final int mouseX, final int mouseY) {
	}

	/** Called in every tick. */
	default void tick() {
	}

	/** Answers with whether the click was meant for the part, so that the screen does not hear of it or of its release. */
	boolean onPress(int mouseX, int mouseY, int button) throws IOException;

	/** Called while the button is held that {@link #onPress} answered to. */
	default void onDrag(final int mouseX, final int mouseY) {
	}

	default void onRelease() {
	}

	/** Answers with whether the wheel was turned over the part. {@code lines} is 1 or -1. */
	default boolean onWheel(final int mouseX, final int mouseY, final int lines) {
		return false;
	}

	/** Answers with whether the key was meant for the part. */
	default boolean onKey(final char letter, final int key) {
		return false;
	}
}
