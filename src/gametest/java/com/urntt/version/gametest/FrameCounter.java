package com.urntt.version.gametest;

/** The number of frames the game has drawn since it started. Only used on the client thread. */
public final class FrameCounter {
	private static long frames;

	private FrameCounter() {
	}

	public static void countFrame() {
		frames++;
	}

	static long frames() {
		return frames;
	}
}
