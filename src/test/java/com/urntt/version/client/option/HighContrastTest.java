package com.urntt.version.client.option;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

final class HighContrastTest {
	private static final int USUAL = 0xFF123456;

	/** A resource pack's texture with {@code scale} pixels for each of vanilla's. */
	private static BufferedImage paint(final int scale) {
		BufferedImage usual = new BufferedImage(256 * scale, 256 * scale, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < usual.getHeight(); y++) {
			for (int x = 0; x < usual.getWidth(); x++) {
				usual.setRGB(x, y, USUAL);
			}
		}
		return HighContrast.paintWidgets(usual);
	}

	@Test
	void buttonsArePaintedInEverySize() {
		for (int scale : new int[] {1, 2, 4}) {
			BufferedImage painted = paint(scale);
			assertEquals(256 * scale, painted.getWidth());
			int[][] buttons = {{46, HighContrast.UNUSABLE, 0xFF000000}, {66, HighContrast.BRIGHT, 0xFF000000}, {86, HighContrast.BRIGHT, HighContrast.POINTED}};
			for (int[] button : buttons) {
				assertEquals(0, painted.getRGB(0, button[0] * scale), "a corner");
				assertEquals(button[1], painted.getRGB(100 * scale, button[0] * scale), "the upper edge");
				assertEquals(button[1], painted.getRGB(199 * scale + scale - 1, (button[0] + 10) * scale), "the right edge");
				assertEquals(button[2], painted.getRGB(100 * scale, (button[0] + 10) * scale), "the inside");
				assertEquals(USUAL, painted.getRGB(200 * scale, (button[0] + 10) * scale), "what is beside it");
			}
		}
	}

	@Test
	void theHotbarStays() {
		BufferedImage painted = paint(2);
		for (int y = 0; y < 46 * 2; y++) {
			for (int x = 0; x < painted.getWidth(); x++) {
				assertEquals(USUAL, painted.getRGB(x, y));
			}
		}
	}

	@Test
	void theLocksDiffer() {
		BufferedImage painted = paint(1);
		int differences = 0;
		for (int y = 146; y < 166; y++) {
			for (int x = 0; x < 20; x++) {
				differences += painted.getRGB(x, y) == painted.getRGB(x + 20, y) ? 0 : 1;
			}
		}
		assertTrue(differences > 5, "an open lock should not look like a closed one, but differs in " + differences + " pixels");
	}
}
