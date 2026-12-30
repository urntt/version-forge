package com.urntt.version.client.assets;

import com.urntt.version.client.assets.Collage.Area;
import com.urntt.version.client.assets.Collage.Turn;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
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
		private final Feature feature;
		private final boolean isOverOlder;
		private final List<String> sources;
		private final Painter painter;

		private Rebuilt(final Feature feature, final boolean isOverOlder, final Painter painter, final String... sources) {
			this.feature = feature;
			this.isOverOlder = isOverOlder;
			this.sources = Collections.unmodifiableList(Arrays.asList(sources));
			this.painter = painter;
		}

		/** The feature that shows it. */
		Feature feature() {
			return this.feature;
		}

		/** Whether only parts of it are new, so that {@link #paint} needs 1.8.9's picture before the others. */
		boolean isOverOlder() {
			return this.isOverOlder;
		}

		/** The newer release's textures it is made of. */
		List<String> sources() {
			return this.sources;
		}

		/** @param sources the pictures of {@link #sources()}, in the same order, after 1.8.9's if {@link #isOverOlder()} */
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
		/** The upper side, unless the model turns the box over. */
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

		/** The four sides in a row. */
		Area edges() {
			return new Area(this.left.x, this.left.y, 2 * (this.left.width + this.front.width), this.left.height);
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
	private static final String VILLAGER = "entity/villager/villager";
	/** Those of the plains. 1.8.9 has no villagers of other places. */
	private static final String VILLAGER_CLOTHES = "entity/villager/type/plains";
	private static final int MOB_TEXTURE = 64;
	private static final int CUBE = 8;
	/** The newer title has this many pixels where 1.8.9's has one. */
	private static final int TITLE_SCALE = 4;
	private static final int CLOCK_FRAMES = 64;
	private static final int COMPASS_FRAMES = 32;

	private static final Map<String, Rebuilt> ALL = new TreeMap<>();

	static {
		addBlocksAndItems();
		addMobs();
		addScreens();
	}

	private RebuiltTextures() {
	}

	private static void add(final Feature feature, final String name, final Painter painter, final String... sources) {
		ALL.put(name, new Rebuilt(feature, false, painter, sources));
	}

	private static void addBlocksAndItems() {
		Feature feature = Features.BLOCK_ITEM_TEXTURES;
		// The other chests look as they did.
		add(feature, "entity/chest/ender", sources -> chest(sources.get(0)), "entity/chest/ender");
		add(feature, "entity/sign", sources -> sign(sources.get(0)), "block/oak_sign");
		add(feature, "blocks/bed_feet_top", sources -> bedTop(sources.get(0)), "block/red_bed_foot_up");
		add(feature, "blocks/bed_head_top", sources -> bedTop(sources.get(0)), "block/red_bed_head_up");
		add(feature, "blocks/bed_feet_side", sources -> bedSide(sources.get(0), true, false), "block/red_bed_foot_east");
		add(feature, "blocks/bed_head_side", sources -> bedSide(sources.get(0), false, true), "block/red_bed_head_east");
		add(feature, "blocks/bed_feet_end", sources -> bedSide(sources.get(0), true, true), "block/red_bed_foot_south");
		add(feature, "blocks/bed_head_end", sources -> bedSide(sources.get(0), true, true), "block/bed_head_north");
		add(feature, "blocks/redstone_dust_line", sources -> new Collage(TILE, TILE)
				.put(sources.get(0), Area.of(sources.get(0)), 0, 0, Turn.QUARTER).picture(), "block/redstone_dust_line1");
		add(feature, "blocks/redstone_dust_cross", RebuiltTextures::dustCross,
				"block/redstone_dust_line0", "block/redstone_dust_line1", "block/redstone_dust_dot");
		add(feature, "blocks/water_still", sources -> tinted(sources.get(0), WATER), "block/water_still");
		add(feature, "blocks/water_flow", sources -> tinted(sources.get(0), WATER), "block/water_flow");
		addStrip(feature, "items/clock", CLOCK_FRAMES);
		addStrip(feature, "items/compass", COMPASS_FRAMES);
	}

	private static void addMobs() {
		Feature feature = Features.MOB_TEXTURES;
		add(feature, "entity/cow/cow", sources -> cow(sources.get(0)), "entity/cow/cow_temperate");
		add(feature, "entity/cow/mooshroom", sources -> cow(sources.get(0)), "entity/cow/mooshroom_red");
		add(feature, "entity/pig/pig", sources -> upperHalf(sources.get(0)), "entity/pig/pig_temperate");
		add(feature, "entity/pig/pig_saddle", sources -> upperHalf(sources.get(0)), "entity/equipment/pig_saddle/saddle");
		add(feature, "entity/slime/magmacube", sources -> magmaCube(sources.get(0)), "entity/slime/magmacube");
		add(feature, "entity/zombie/zombie_villager", RebuiltTextures::zombieVillager,
				"entity/zombie_villager/zombie_villager", "entity/zombie_villager/type/plains");
		add(feature, "entity/villager/villager", RebuiltTextures::villager, VILLAGER, VILLAGER_CLOTHES);
		// What the newer release makes of villagers whose exact trade it does not know, as here.
		Map<String, String> professions = new TreeMap<>();
		professions.put("farmer", "farmer");
		professions.put("librarian", "librarian");
		professions.put("priest", "cleric");
		professions.put("smith", "armorer");
		professions.put("butcher", "butcher");
		professions.forEach((older, newer) -> add(feature, "entity/villager/" + older, RebuiltTextures::villager,
				VILLAGER, VILLAGER_CLOTHES, "entity/villager/profession/" + newer));
	}

	private static void addScreens() {
		addScreen("gui/widgets", sources -> new Collage(sources.get(0)).replace(sources.get(1), 0, 86)
				.replace(sources.get(2), 0, 166).replace(sources.get(3), 20, 166).picture(),
				"gui/sprites/widget/button_highlighted", "gui/sprites/widget/locked_button_highlighted",
				"gui/sprites/widget/unlocked_button_highlighted");
		addScreen("gui/icons", sources -> new Collage(sources.get(0)).replace(sources.get(1), 16, 9)
				.replace(sources.get(2), 25, 9).picture(), "gui/sprites/hud/armor_empty", "gui/sprites/hud/armor_half");
		// The rest of these two has not changed, but lies in files of its own now.
		addScreen("gui/container/anvil", sources -> withPart(sources, new Area(0, 0, 176, 166)), "gui/container/anvil");
		addScreen("gui/book", sources -> withPart(sources, new Area(0, 0, 192, 192)), "gui/book");
		add(Features.SCREEN_TEXTURES, "gui/title/minecraft", sources -> title(sources.get(0)), "gui/title/minecraft");
	}

	private static void addScreen(final String name, final Painter painter, final String... sources) {
		ALL.put(name, new Rebuilt(Features.SCREEN_TEXTURES, true, painter, sources));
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
	private static void addStrip(final Feature feature, final String name, final int frames) {
		List<String> sources = new ArrayList<>();
		for (int frame = 0; frame < frames; frame++) {
			sources.add(String.format(Locale.ROOT, "%s_%02d", name.replace("items/", "item/"), frame));
		}
		add(feature, name, pictures -> {
			Collage collage = new Collage(TILE, TILE * frames);
			for (int frame = 0; frame < frames; frame++) {
				collage.put(pictures.get(frame), 0, TILE * frame);
			}
			return collage.picture();
		}, sources.toArray(new String[0]));
	}

	/** The newer textures of some mobs have parts below that 1.8.9's models lack, or nothing at all. */
	private static BufferedImage upperHalf(final BufferedImage newer) {
		return new Collage(MOB_TEXTURE, MOB_TEXTURE / 2).put(newer, new Area(0, 0, MOB_TEXTURE, MOB_TEXTURE / 2), 0, 0, Turn.NONE).picture();
	}

	/** Newer cows have a muzzle. 1.8.9's have a flat face, so its front is painted where it sits. */
	private static BufferedImage cow(final BufferedImage newer) {
		return new Collage(upperHalf(newer)).put(newer, new Area(2, 34, 6, 3), 7, 11, Turn.NONE).picture();
	}

	/**
	 * A magma cube consists of eight slices. 1.8.9's lie on top of each other in the texture. Their edges have to be right;
	 * between the slices one only sees something while it jumps.
	 */
	private static BufferedImage magmaCube(final BufferedImage newer) {
		Collage collage = new Collage(MOB_TEXTURE, MOB_TEXTURE / 2);
		Box[] older = new Box[CUBE];
		Box[] slices = new Box[CUBE];
		for (int slice = 0; slice < CUBE; slice++) {
			older[slice] = slice == 2 ? new Box(24, 10, CUBE, 1, CUBE) : slice == 3 ? new Box(24, 19, CUBE, 1, CUBE) : new Box(0, slice, CUBE, 1, CUBE);
			slices[slice] = new Box(slice / 4 * 32, slice % 4 * 9, CUBE, 1, CUBE);
		}
		for (int slice = CUBE - 1; slice >= 0; slice--) {
			collage.put(newer, slices[slice].first, older[slice].first, Turn.NONE);
			collage.put(newer, slices[slice].second, older[slice].second, Turn.NONE);
		}
		for (int slice = 0; slice < CUBE; slice++) {
			collage.put(newer, slices[slice].edges(), older[slice].edges(), Turn.NONE);
		}
		return collage.put(newer, new Area(24, 40, TILE, CUBE), 0, TILE, Turn.NONE).picture();
	}

	/** Newer villagers wear their clothes over each other. 1.8.9's have no hats, so those are painted on the head. */
	private static BufferedImage villager(final List<BufferedImage> newer) {
		Collage collage = new Collage(MOB_TEXTURE, MOB_TEXTURE);
		newer.forEach(clothes -> collage.put(clothes, 0, 0));
		Box head = new Box(0, 0, 8, 10, 8);
		Box hat = new Box(32, 0, 8, 10, 8);
		for (BufferedImage clothes : newer) {
			collage.put(clothes, hat.first, head.first, Turn.NONE).put(clothes, hat.second, head.second, Turn.NONE)
					.put(clothes, hat.edges(), head.edges(), Turn.NONE);
		}
		return collage.picture();
	}

	/** 1.8.9's zombie villagers have the body of a zombie, which is less deep, and no robe over it. */
	private static BufferedImage zombieVillager(final List<BufferedImage> newer) {
		BufferedImage dressed = villager(newer);
		Collage collage = new Collage(MOB_TEXTURE, MOB_TEXTURE);
		collage.put(dressed, new Area(0, 0, 32, 18), 0, 32, Turn.NONE);
		Box body = new Box(16, 16, 8, 12, 4);
		// The body, and the upper part of the robe over it.
		for (Box part : new Box[] {new Box(16, 20, 8, 12, 6), new Box(0, 38, 8, 12, 6)}) {
			collage.put(dressed, part.front, body.front, Turn.NONE).put(dressed, part.back, body.back, Turn.NONE)
					.put(dressed, part.left.inner(1, 0), body.left, Turn.NONE).put(dressed, part.right.inner(1, 0), body.right, Turn.NONE)
					.put(dressed, part.first.inner(0, 1), body.first, Turn.NONE).put(dressed, part.second.inner(0, 1), body.second, Turn.NONE);
		}
		return collage.put(dressed, new Area(44, 22, TILE, TILE), 40, 16, Turn.NONE)
				.put(dressed, new Area(0, 22, TILE, TILE), 0, 16, Turn.NONE).picture();
	}

	/** Puts {@code part} of the newer picture over 1.8.9's. */
	private static BufferedImage withPart(final List<BufferedImage> sources, final Area part) {
		return new Collage(sources.get(0)).replace(sources.get(1), part, 0, 0).picture();
	}

	/** 1.8.9 draws the title in two halves, the second from below the first, and in the middle of 274 pixels. */
	private static BufferedImage title(final BufferedImage newer) {
		int half = 155 * TITLE_SCALE;
		int height = 44 * TITLE_SCALE;
		int margin = (274 * TITLE_SCALE - newer.getWidth()) / 2;
		Collage collage = new Collage(256 * TITLE_SCALE, 256 * TITLE_SCALE);
		collage.put(newer, new Area(0, 0, half - margin, height), margin, 0, Turn.NONE);
		return collage.put(newer, new Area(half - margin, 0, newer.getWidth() - half + margin, height), 0, 45 * TITLE_SCALE, Turn.NONE).picture();
	}
}
