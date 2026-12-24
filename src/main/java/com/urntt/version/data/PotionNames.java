package com.urntt.version.data;

import com.google.gson.JsonParseException;
import java.util.Arrays;

/** What newer versions call the potions, which in 1.8.9 are numbers. */
public final class PotionNames {
	/** By the number's last four digits in binary; others are awkward or have no effect. */
	private static final String[] EFFECTS = {null, "regeneration", "swiftness", "fire_resistance", "poison", "healing", "night_vision", null,
			"weakness", "strength", "slowness", "leaping", "harming", "water_breathing", "invisibility", null};
	private static final int EFFECT = 15;
	private static final int WITH_WART = 16;
	private static final int STRONG = 32;
	private static final int LONG = 64;
	private static final int THROWN = 16384;
	private static final String STRONG_PREFIX = "strong_";
	private static final String LONG_PREFIX = "long_";

	private PotionNames() {
	}

	/** The name without a namespace. */
	public static String of(final int metadata) {
		String effect = EFFECTS[metadata & EFFECT];
		if (effect != null) {
			return ((metadata & STRONG) != 0 ? STRONG_PREFIX : (metadata & LONG) != 0 ? LONG_PREFIX : "") + effect;
		}
		return (metadata & ~THROWN) == 0 ? "water" : (metadata & WITH_WART) != 0 ? "awkward" : (metadata & STRONG) != 0 ? "thick" : "mundane";
	}

	/** @throws JsonParseException if 1.8.9 has no such potion */
	public static void check(final String name) {
		String effect = name.startsWith(STRONG_PREFIX) ? name.substring(STRONG_PREFIX.length())
				: name.startsWith(LONG_PREFIX) ? name.substring(LONG_PREFIX.length()) : name;
		if (!Arrays.asList(EFFECTS).contains(effect) && !Arrays.asList("water", "awkward", "thick", "mundane").contains(name)) {
			throw new JsonParseException("1.8.9 has no potion " + name);
		}
	}
}
