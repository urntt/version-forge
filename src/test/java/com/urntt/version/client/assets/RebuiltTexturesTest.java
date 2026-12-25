package com.urntt.version.client.assets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.urntt.version.client.assets.RebuiltTextures.Rebuilt;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Checks that every spot of a chest, sign, and bed keeps its place in the world when its texture is put together anew.
 * The test's pictures have the place of each pixel as its color: from the left, from the top, and from the front.
 */
class RebuiltTexturesTest {
	private static final int OPAQUE = 0xFF000000;

	/** Tells which place in the world the pixel {@code across}, {@code down} of a side shows. */
	private interface Side {
		int[] place(int across, int down);
	}

	private static BufferedImage empty(final int width, final int height) {
		return new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
	}

	private static int color(final int[] place) {
		return OPAQUE | place[0] + 1 << 16 | place[1] + 1 << 8 | place[2] + 1;
	}

	private static void draw(final BufferedImage picture, final int x, final int y, final int width, final int height, final Side side) {
		for (int down = 0; down < height; down++) {
			for (int across = 0; across < width; across++) {
				picture.setRGB(x + across, y + down, color(side.place(across, down)));
			}
		}
	}

	/**
	 * Draws a box as both games unfold it, with its left upper corner at 0, {@code v}. Its own axes go right, and in 1.8.9
	 * down and to the back; the newer release has chests whose axes go up and to the front.
	 *
	 * @param mark added to every height, to tell boxes apart
	 */
	private static void box(final BufferedImage picture, final int v, final int width, final int height, final int depth,
			final int mark, final boolean newer) {
		int down = newer ? -1 : 1;
		// Counted from the top and from the front.
		int top = newer ? height - 1 : 0;
		int front = newer ? depth - 1 : 0;
		int below = v + depth;
		draw(picture, 0, below, depth, height, (s, t) -> new int[] {-1, mark + top + down * t, front + down * (depth - 1 - s)});
		draw(picture, depth + width, below, depth, height, (s, t) -> new int[] {60, mark + top + down * t, front + down * s});
		draw(picture, depth, below, width, height, (s, t) -> new int[] {s, mark + top + down * t, newer ? 60 : -1});
		draw(picture, 2 * depth + width, below, width, height, (s, t) -> new int[] {width - 1 - s, mark + top + down * t, newer ? -1 : 60});
		draw(picture, depth, v, width, depth, (s, t) -> new int[] {s, newer ? 200 : 199, front + down * (depth - 1 - t)});
		draw(picture, depth + width, v, width, depth, (s, t) -> new int[] {s, newer ? 199 : 200, front + down * (depth - 1 - t)});
	}

	private static BufferedImage chest(final boolean newer) {
		BufferedImage picture = empty(64, 64);
		box(picture, 0, 14, 5, 14, 0, newer);
		box(picture, 19, 14, 10, 14, 50, newer);
		box(picture, 0, 2, 4, 1, 100, newer);
		return picture;
	}

	private static void assertSame(final BufferedImage expected, final BufferedImage actual, final String name) {
		assertEquals(expected.getWidth() + "x" + expected.getHeight(), actual.getWidth() + "x" + actual.getHeight(), name);
		for (int y = 0; y < expected.getHeight(); y++) {
			for (int x = 0; x < expected.getWidth(); x++) {
				assertEquals(Integer.toHexString(expected.getRGB(x, y)), Integer.toHexString(actual.getRGB(x, y)), name + " at " + x + ", " + y);
			}
		}
	}

	private static BufferedImage paint(final String name, final BufferedImage... sources) {
		return RebuiltTextures.all().get(name).paint(Arrays.asList(sources));
	}

	@Test
	void enderChestsKeepTheirSides() {
		BufferedImage old = chest(false);
		BufferedImage newer = chest(true);
		assertNotEquals(old.getRGB(14, 0), newer.getRGB(14, 0));
		assertSame(old, paint("entity/chest/ender", newer), "the chest");
	}

	@Test
	void signsKeepTheirSides() {
		BufferedImage newer = empty(32, 32);
		sides(newer, 24, 12, 2, 0, new int[] {0, 2, 0, 16, 24, 2, 24, 16, 0, 28});
		draw(newer, 0, 0, 24, 2, (s, t) -> new int[] {s, 199, 1 - t});
		sides(newer, 2, 14, 2, 100, new int[] {28, 0, 28, 16, 30, 0, 30, 16, 28, 30});
		BufferedImage old = empty(64, 32);
		box(old, 0, 24, 12, 2, 0, false);
		box(old, 14, 2, 14, 2, 100, false);
		// The post goes on inside the board.
		for (int pixel = 0; pixel < 4; pixel++) {
			old.setRGB(2 + pixel % 2, 14 + pixel / 2, 0);
		}
		assertSame(old, paint("entity/sign", newer), "the sign");
	}

	/** The front, back, right, left, and lower side of a block's part, where {@code corners} says. The front is the south. */
	private static void sides(final BufferedImage picture, final int width, final int height, final int depth, final int mark,
			final int[] corners) {
		draw(picture, corners[0], corners[1], width, height, (s, t) -> new int[] {s, mark + t, -1});
		draw(picture, corners[2], corners[3], width, height, (s, t) -> new int[] {width - 1 - s, mark + t, 60});
		draw(picture, corners[4], corners[5], depth, height, (s, t) -> new int[] {60, mark + t, s});
		draw(picture, corners[6], corners[7], depth, height, (s, t) -> new int[] {-1, mark + t, depth - 1 - s});
		draw(picture, corners[8], corners[9], width, depth, (s, t) -> new int[] {s, 200, t});
	}

	/** Seen from above, with the head to the south in 1.8.9's model and to the north in the newer one. */
	@Test
	void bedsKeepTheirTop() {
		BufferedImage newer = empty(16, 16);
		draw(newer, 0, 0, 16, 16, (s, t) -> new int[] {15 - s, 0, 15 - t});
		BufferedImage old = empty(16, 16);
		draw(old, 0, 0, 16, 16, (s, t) -> new int[] {t, 0, s});
		assertSame(old, paint("blocks/bed_feet_top", newer), "the foot");
		assertSame(old, paint("blocks/bed_head_top", newer), "the head");
	}

	@Test
	void bedsHaveNoLegsWithinTheirLegs() {
		BufferedImage newer = empty(16, 16);
		draw(newer, 0, 7, 16, 9, (s, t) -> new int[] {s, t, 0});
		check(newer, "blocks/bed_feet_side", "###.............");
		check(newer, "blocks/bed_head_side", ".............###");
		check(newer, "blocks/bed_feet_end", "###..........###");
		check(newer, "blocks/bed_head_end", "###..........###");
	}

	private static void check(final BufferedImage newer, final String name, final String legs) {
		BufferedImage old = paint(name, newer);
		for (int x = 0; x < 16; x++) {
			for (int y = 0; y < 16; y++) {
				assertEquals(y < 13 || legs.charAt(x) == '#' ? newer.getRGB(x, y) : 0, old.getRGB(x, y), name + " at " + x + ", " + y);
			}
		}
	}

	/** The dust lies from north to south in the newer textures, and from west to east in 1.8.9's line. */
	@Test
	void dustLiesAcross() {
		BufferedImage first = empty(16, 16);
		draw(first, 7, 0, 1, 16, (s, t) -> new int[] {1, t, 0});
		BufferedImage second = empty(16, 16);
		draw(second, 5, 0, 1, 16, (s, t) -> new int[] {2, t, 0});
		BufferedImage dot = empty(16, 16);
		draw(dot, 6, 6, 4, 4, (s, t) -> new int[] {3, s, t});
		BufferedImage line = paint("blocks/redstone_dust_line", second);
		BufferedImage cross = paint("blocks/redstone_dust_cross", first, second, dot);
		for (int x = 0; x < 16; x++) {
			for (int y = 0; y < 16; y++) {
				int across = y == 5 ? second.getRGB(5, 15 - x) : 0;
				assertEquals(across, line.getRGB(x, y), "the line at " + x + ", " + y);
				int below = across != 0 ? across : first.getRGB(x, y);
				assertEquals(dot.getRGB(x, y) != 0 ? dot.getRGB(x, y) : below, cross.getRGB(x, y), "the cross at " + x + ", " + y);
			}
		}
	}

	@Test
	void waterGetsItsColor() {
		BufferedImage gray = empty(1, 3);
		gray.setRGB(0, 0, 0xB4FFFFFF);
		gray.setRGB(0, 1, 0xB4808080);
		gray.setRGB(0, 2, 0xFF000000);
		for (String name : new String[] {"blocks/water_still", "blocks/water_flow"}) {
			BufferedImage water = paint(name, gray);
			assertEquals("b43f76e4 b41f3b72 ff000000", Integer.toHexString(water.getRGB(0, 0)) + " " + Integer.toHexString(water.getRGB(0, 1))
					+ " " + Integer.toHexString(water.getRGB(0, 2)), name);
		}
	}

	@Test
	void clocksAndCompassesBecomeStrips() {
		checkStrip("clock", 64);
		checkStrip("compass", 32);
	}

	private static void checkStrip(final String item, final int length) {
		Rebuilt rebuilt = RebuiltTextures.all().get("items/" + item);
		assertEquals(length, rebuilt.sources().size());
		List<BufferedImage> frames = new ArrayList<>();
		for (int frame = 0; frame < length; frame++) {
			assertEquals("item/" + item + (frame < 10 ? "_0" : "_") + frame, rebuilt.sources().get(frame));
			int number = frame;
			BufferedImage picture = empty(16, 16);
			draw(picture, 0, 0, 16, 16, (s, t) -> new int[] {number, s, t});
			frames.add(picture);
		}
		BufferedImage strip = rebuilt.paint(frames);
		assertEquals(16 * length, strip.getHeight());
		for (int y = 0; y < strip.getHeight(); y++) {
			assertEquals(color(new int[] {y / 16, 3, y % 16}), strip.getRGB(3, y));
		}
	}

	/** What the parts are made of has to be downloaded, and nothing is both renamed and rebuilt. */
	@Test
	void everyTextureIsListed() {
		NewerFiles files = NewerFiles.load();
		for (Map.Entry<String, Rebuilt> rebuilt : RebuiltTextures.all().entrySet()) {
			assertFalse(files.replacements().containsKey(rebuilt.getKey()), rebuilt.getKey());
			for (String source : rebuilt.getValue().sources()) {
				assertEquals("textures/" + source + ".png", String.valueOf(files.texture(source)), rebuilt.getKey());
			}
		}
		for (String newer : files.replacements().values()) {
			assertEquals("textures/" + newer + ".png", String.valueOf(files.texture(newer)));
		}
	}
}
