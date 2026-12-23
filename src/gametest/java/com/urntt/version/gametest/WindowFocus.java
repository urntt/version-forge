package com.urntt.version.gametest;

import net.minecraft.client.Minecraft;

/** Makes the game turn the player with the mouse although no window manager gives its window the focus. */
public final class WindowFocus {
	private static boolean pretended;

	private WindowFocus() {
	}

	public static boolean isPretended() {
		return pretended;
	}

	static void pretend(final Minecraft client, final boolean focused) {
		pretended = focused;
		client.inGameHasFocus = focused;
	}
}
