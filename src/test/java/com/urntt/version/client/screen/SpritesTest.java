package com.urntt.version.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class SpritesTest {
	@Test
	void aPictureOfTheSameSizeStaysWhole() {
		assertEquals("[0, 0, 26]", pieces(26, 26, 10));
	}

	@Test
	void theMiddleRepeatsBetweenTheEdges() {
		assertEquals("[0, 0, 10] [10, 10, 6] [16, 10, 6] [22, 10, 3] [25, 16, 10]", pieces(35, 26, 10));
	}

	@Test
	void theEdgesAreCutIfThereIsNoRoom() {
		assertEquals("[0, 0, 6] [6, 20, 6]", pieces(12, 26, 10));
	}

	private static String pieces(final int length, final int whole, final int border) {
		return Sprites.pieces(length, whole, border).stream().map(Arrays::toString).collect(Collectors.joining(" "));
	}
}
