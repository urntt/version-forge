package com.urntt.version.client.assets;

import com.urntt.version.client.assets.Collage.Area;
import com.urntt.version.client.assets.Collage.Turn;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * The textures that the newer release arranges differently, and how 1.8.9's are put together from them. The names on both
 * sides are paths below the folder for textures, without an ending.
 */
final class RebuiltTextures {
	/** One of 1.8.9's textures. */
	static final class Rebuilt {
		private final List<String> sources;
		private final Painter painter;

		private Rebuilt(final Painter painter, final String... sources) {
			this.sources = Collections.unmodifiableList(Arrays.asList(sources));
			this.painter = painter;
		}

		/** The newer release's textures it is made of. */
		List<String> sources() {
			return this.sources;
		}

		/** @param sources the pictures of {@link #sources()}, in the same order */
		BufferedImage paint(final List<BufferedImage> sources) {
			return this.painter.paint(sources);
		}
	}

	/** Puts a texture together from pictures. */
	private interface Painter {
		BufferedImage paint(List<BufferedImage> sources);
	}

	/** Where a texture has the six sides of a box with these sizes, whose part of the texture starts at {@code u}, {@code v}. */
	private static final class Box {
		final Area left;
		final Area right;
		final Area first;
		final Area second;
		final Area front;
		final Area back;

		Box(final int u, final int v, final int width, final int height, final int depth) {
			int below = v + depth;
			this.left = new Area(u, below, depth, height);
			this.front = new Area(u + depth, below, width, height);
			this.right = new Area(u + depth + width, below, depth, height);
			this.back = new Area(u + 2 * depth + width, below, width, height);
			this.first = new Area(u + depth, v, width, depth);
			this.second = new Area(u + depth + width, v, width, depth);
		}
	}

	private static final int TILE = 16;
	private static final int CHEST_TEXTURE = 64;
	private static final int CHEST_WIDTH = 14;
	private static final int CHEST_DEPTH = 14;
	private static final int LID_HEIGHT = 5;
	private static final int BASE_HEIGHT = 10;
	private static final int BASE_V = 19;
	private static final int LOCK_HEIGHT = 4;
	/** Where the legs of a bed start, and their size. */
	private static final int LEGS_Y = 13;
	private static final int LEG = 3;
	/** The color of water in most of the newer release's biomes. Its texture is gray, that of 1.8.9 is blue itself. */
	private static final int WATER = 0x3F76E4;
	private static final int CLOCK_FRAMES = 64;
	private static final int COMPASS_FRAMES = 32;

	private static final Map<String, Rebuilt> ALL = new TreeMap<>();

	static {
		// The other chests look as they did.
		ALL.put("entity/chest/ender", new Rebuilt(sources -> chest(sources.get(0)), "entity/chest/ender"));
		ALL.put("entity/sign", new Rebuilt(sources -> sign(sources.get(0)), "block/oak_sign"));
		ALL.put("blocks/bed_feet_top", new Rebuilt(sources -> bedTop(sources.get(0)), "block/red_bed_foot_up"));
		ALL.put("blocks/bed_head_top", new Rebuilt(sources -> bedTop(sources.get(0)), "block/red_bed_head_up"));
		ALL.put("blocks/bed_feet_side", new Rebuilt(sources -> bedSide(sources.get(0), true, false), "block/red_bed_foot_east"));
		ALL.put("blocks/bed_head_side", new Rebuilt(sources -> bedSide(sources.get(0), false, true), "block/red_bed_head_east"));
		ALL.put("blocks/bed_feet_end", new Rebuilt(sources -> bedSide(sources.get(0), true, true), "block/red_bed_foot_south"));
		ALL.put("blocks/bed_head_end", new Rebuilt(sources -> bedSide(sources.get(0), true, true), "block/bed_head_north"));
		ALL.put("blocks/redstone_dust_line", new Rebuilt(sources -> new Collage(TILE, TILE)
				.put(sources.get(0), Area.of(sources.get(0)), 0, 0, Turn.QUARTER).picture(), "block/redstone_dust_line1"));
		ALL.put("blocks/redstone_dust_cross", new Rebuilt(RebuiltTextures::dustCross,
				"block/redstone_dust_line0", "block/redstone_dust_line1", "block/redstone_dust_dot"));
		ALL.put("blocks/water_still", new Rebuilt(sources -> tinted(sources.get(0), WATER), "block/water_still"));
		ALL.put("blocks/water_flow", new Rebuilt(sources -> tinted(sources.get(0), WATER), "block/water_flow"));
		ALL.put("items/clock", strip("item/clock_", CLOCK_FRAMES));
		ALL.put("items/compass", strip("item/compass_", COMPASS_FRAMES));
	}

	private RebuiltTextures() {
	}

	/** Every texture that is put together, by its name in 1.8.9. */
	static Map<String, Rebuilt> all() {
		return Collections.unmodifiableMap(ALL);
	}

	/** 1.8.9 draws the boxes of chests upside down and back to front, and turns them over. */
	private static BufferedImage chest(final BufferedImage newer) {
		Collage collage = new Collage(CHEST_TEXTURE, CHEST_TEXTURE);
		turnBox(collage, newer, new Box(0, 0, CHEST_WIDTH, LID_HEIGHT, CHEST_DEPTH));
		turnBox(collage, newer, new Box(0, BASE_V, CHEST_WIDTH, BASE_HEIGHT, CHEST_DEPTH));
		turnBox(collage, newer, new Box(0, 0, 2, LOCK_HEIGHT, 1));
		return collage.picture();
	}

	private static void turnBox(final Collage collage, final BufferedImage newer, final Box box) {
		collage.put(newer, box.left, box.left, Turn.HALF);
		collage.put(newer, box.right, box.right, Turn.HALF);
		collage.put(newer, box.back, box.front, Turn.HALF);
		collage.put(newer, box.front, box.back, Turn.HALF);
		collage.put(newer, box.second, box.first, Turn.UPSIDE_DOWN);
		collage.put(newer, box.first, box.second, Turn.UPSIDE_DOWN);
	}

	private static BufferedImage sign(final BufferedImage newer) {
		Collage collage = new Collage(64, 32);
		Box board = new Box(0, 0, 24, 12, 2);
		collage.put(newer, new Area(0, 2, 24, 12), board.front, Turn.NONE);
		collage.put(newer, new Area(0, 16, 24, 12), board.back, Turn.NONE);
		collage.put(newer, new Area(24, 2, 2, 12), board.right, Turn.NONE);
		collage.put(newer, new Area(24, 16, 2, 12), board.left, Turn.NONE);
		collage.put(newer, new Area(0, 0, 24, 2), board.first, Turn.NONE);
		collage.put(newer, new Area(0, 28, 24, 2), board.second, Turn.UPSIDE_DOWN);
		Box post = new Box(0, 14, 2, 14, 2);
		collage.put(newer, new Area(28, 0, 2, 14), post.front, Turn.NONE);
		collage.put(newer, new Area(28, 16, 2, 14), post.back, Turn.NONE);
		collage.put(newer, new Area(30, 0, 2, 14), post.right, Turn.NONE);
		collage.put(newer, new Area(30, 16, 2, 14), post.left, Turn.NONE);
		collage.put(newer, new Area(28, 30, 2, 2), post.second, Turn.UPSIDE_DOWN);
		return collage.picture();
	}

	/** 1.8.9's model has the head of the bed on the other side, and a texture that lies across. */
	private static BufferedImage bedTop(final BufferedImage newer) {
		return new Collage(TILE, TILE).put(newer, Area.of(newer), 0, 0, Turn.QUARTER_MIRRORED).picture();
	}

	/** The newer textures also have the hidden sides of the legs, which 1.8.9's model would show. */
	private static BufferedImage bedSide(final BufferedImage newer, final boolean leftLeg, final boolean rightLeg) {
		Collage collage = new Collage(TILE, TILE).put(newer, new Area(0, 0, TILE, LEGS_Y), 0, 0, Turn.NONE);
		if (leftLeg) {
			collage.put(newer, new Area(0, LEGS_Y, LEG, LEG), 0, LEGS_Y, Turn.NONE);
		}
		if (rightLeg) {
			collage.put(newer, new Area(TILE - LEG, LEGS_Y, LEG, LEG), TILE - LEG, LEGS_Y, Turn.NONE);
		}
		return collage.picture();
	}

	private static BufferedImage dustCross(final List<BufferedImage> newer) {
		return new Collage(TILE, TILE).put(newer.get(0), 0, 0).put(newer.get(1), Area.of(newer.get(1)), 0, 0, Turn.QUARTER)
				.put(newer.get(2), 0, 0).picture();
	}

	private static BufferedImage tinted(final BufferedImage newer, final int tint) {
		BufferedImage picture = new BufferedImage(newer.getWidth(), newer.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < newer.getHeight(); y++) {
			for (int x = 0; x < newer.getWidth(); x++) {
				int color = newer.getRGB(x, y);
				int tinted = color & 0xFF000000;
				for (int shift = 0; shift <= 16; shift += 8) {
					tinted |= (color >> shift & 0xFF) * (tint >> shift & 0xFF) / 0xFF << shift;
				}
				picture.setRGB(x, y, tinted);
			}
		}
		return picture;
	}

	/** The newer release has a texture for each position of the hands or the needle, 1.8.9 a strip of them. */
	private static Rebuilt strip(final String prefix, final int frames) {
		List<String> sources = new ArrayList<>();
		for (int frame = 0; frame < frames; frame++) {
			sources.add(String.format(Locale.ROOT, "%s%02d", prefix, frame));
		}
		return new Rebuilt(pictures -> {
			Collage collage = new Collage(TILE, TILE * frames);
			for (int frame = 0; frame < frames; frame++) {
				collage.put(pictures.get(frame), 0, TILE * frame);
			}
			return collage.picture();
		}, sources.toArray(new String[0]));
	}
}
