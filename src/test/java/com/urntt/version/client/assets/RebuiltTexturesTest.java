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

	/** A picture in which every pixel has a color of its own, which tells its place and {@code mark}. */
	private static BufferedImage unique(final int width, final int height, final int mark) {
		BufferedImage picture = empty(width, height);
		draw(picture, 0, 0, width, height, (s, t) -> new int[] {mark + s / 200, s % 200, t});
		return picture;
	}

	/** Checks that a part of a texture comes from a place in {@code source}. */
	private static void assertPart(final BufferedImage actual, final int x, final int y, final int width, final int height,
			final BufferedImage source, final int sourceX, final int sourceY) {
		assertSame(source.getSubimage(sourceX, sourceY, width, height), actual.getSubimage(x, y, width, height), "the part at " + x + ", " + y);
	}

	@Test
	void cowsHaveTheirMuzzleOnTheFace() {
		BufferedImage newer = unique(64, 64, 0);
		for (String name : new String[] {"entity/cow/cow", "entity/cow/mooshroom"}) {
			BufferedImage cow = paint(name, newer);
			assertEquals(32, cow.getHeight());
			// The face is 8 x 8 pixels from 6, 6 on. The muzzle sits in the middle, a pixel above its lower edge.
			assertPart(cow, 6, 6, 8, 5, newer, 6, 6);
			assertPart(cow, 7, 11, 6, 3, newer, 2, 34);
			assertPart(cow, 6, 11, 1, 3, newer, 6, 11);
			assertPart(cow, 13, 11, 1, 3, newer, 13, 11);
			assertPart(cow, 0, 14, 64, 18, newer, 0, 14);
		}
	}

	@Test
	void pigsKeepTheirPlaces() {
		BufferedImage newer = unique(64, 64, 0);
		for (String name : new String[] {"entity/pig/pig", "entity/pig/pig_saddle"}) {
			assertSame(newer.getSubimage(0, 0, 64, 32), paint(name, newer), name);
		}
	}

	@Test
	void magmaCubesKeepTheEdgesOfTheirSlices() {
		BufferedImage newer = unique(64, 64, 0);
		BufferedImage cube = paint("entity/slime/magmacube", newer);
		int[][] older = {{0, 0}, {0, 1}, {24, 10}, {24, 19}, {0, 4}, {0, 5}, {0, 6}, {0, 7}};
		int[][] slices = {{0, 0}, {0, 9}, {0, 18}, {0, 27}, {32, 0}, {32, 9}, {32, 18}, {32, 27}};
		for (int slice = 0; slice < older.length; slice++) {
			assertPart(cube, older[slice][0], older[slice][1] + 8, 32, 1, newer, slices[slice][0], slices[slice][1] + 8);
		}
		assertPart(cube, 8, 0, 8, 8, newer, 8, 0);
		assertPart(cube, 0, 16, 16, 8, newer, 24, 40);
	}

	/** Without a hat, as the newer release's. */
	private static BufferedImage villagerBody() {
		BufferedImage body = unique(64, 64, 0);
		for (int y = 0; y < 18; y++) {
			for (int x = 32; x < 64; x++) {
				body.setRGB(x, y, 0);
			}
		}
		return body;
	}

	@Test
	void villagersWearTheirClothesOverEachOther() {
		BufferedImage body = villagerBody();
		BufferedImage clothes = empty(64, 64);
		draw(clothes, 0, 38, 28, 26, (s, t) -> new int[] {50, s, t});
		BufferedImage trade = empty(64, 64);
		draw(trade, 6, 50, 8, 4, (s, t) -> new int[] {60, s, t});
		// A hat with a front of its own, and something where no side of it is.
		draw(trade, 40, 8, 8, 3, (s, t) -> new int[] {70, s, t});
		draw(trade, 56, 0, 8, 8, (s, t) -> new int[] {80, s, t});
		BufferedImage villager = paint("entity/villager/priest", body, clothes, trade);
		assertPart(villager, 8, 8, 8, 3, trade, 40, 8);
		assertPart(villager, 8, 11, 8, 7, body, 8, 11);
		assertPart(villager, 24, 0, 8, 6, body, 24, 0);
		assertPart(villager, 6, 50, 8, 4, trade, 6, 50);
		assertPart(villager, 14, 50, 14, 4, clothes, 14, 50);
		assertPart(villager, 0, 20, 64, 18, body, 0, 20);
	}

	@Test
	void zombieVillagersFitTheBodyOfAZombie() {
		BufferedImage body = villagerBody();
		BufferedImage robe = empty(64, 64);
		draw(robe, 6, 44, 8, 20, (s, t) -> new int[] {50, s, t});
		BufferedImage zombie = paint("entity/zombie/zombie_villager", body, robe);
		assertPart(zombie, 0, 40, 32, 10, body, 0, 8);
		assertPart(zombie, 24, 32, 8, 6, body, 24, 0);
		assertPart(zombie, 20, 20, 8, 12, robe, 6, 44);
		// The sides are four pixels deep instead of six, so the outer ones are missing. The robe is over them.
		assertPart(zombie, 16, 20, 4, 12, body, 1, 44);
		assertPart(zombie, 28, 20, 4, 12, body, 15, 44);
		assertPart(zombie, 32, 20, 8, 12, body, 20, 44);
		assertPart(zombie, 40, 16, 16, 16, body, 44, 22);
		assertPart(zombie, 0, 16, 4, 16, body, 0, 22);
		assertPart(zombie, 4, 16, 8, 4, body, 4, 22);
	}

	@Test
	void screensOnlyChangeInPlaces() {
		BufferedImage older = unique(256, 256, 0);
		BufferedImage button = unique(200, 20, 50);
		BufferedImage locked = empty(20, 20);
		BufferedImage unlocked = unique(20, 20, 70);
		BufferedImage widgets = paint("gui/widgets", older, button, locked, unlocked);
		assertPart(widgets, 0, 0, 256, 86, older, 0, 0);
		assertPart(widgets, 0, 86, 200, 20, button, 0, 0);
		assertPart(widgets, 0, 106, 256, 60, older, 0, 106);
		assertPart(widgets, 0, 166, 20, 20, locked, 0, 0);
		assertPart(widgets, 20, 166, 20, 20, unlocked, 0, 0);
		BufferedImage icons = paint("gui/icons", older, unique(9, 9, 50), unique(9, 9, 60));
		assertPart(icons, 16, 9, 9, 9, unique(9, 9, 50), 0, 0);
		assertPart(icons, 25, 9, 9, 9, unique(9, 9, 60), 0, 0);
		assertPart(icons, 34, 0, 200, 256, older, 34, 0);
		BufferedImage screen = unique(256, 256, 100);
		BufferedImage anvil = paint("gui/container/anvil", older, screen);
		assertPart(anvil, 0, 0, 176, 166, screen, 0, 0);
		assertPart(anvil, 176, 0, 80, 256, older, 176, 0);
		assertPart(anvil, 0, 166, 176, 90, older, 0, 166);
	}

	/** 1.8.9 draws 155 pixels of the title from 0, 0 and the rest right of them, from 0, 45. */
	@Test
	void theTitleIsInOnePiece() {
		BufferedImage newer = unique(1024, 256, 0);
		BufferedImage title = paint("gui/title/minecraft", newer);
		assertEquals(1024, title.getHeight());
		assertPart(title, 36, 0, 584, 176, newer, 0, 0);
		assertPart(title, 0, 180, 440, 176, newer, 584, 0);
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
