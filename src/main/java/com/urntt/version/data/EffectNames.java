package com.urntt.version.data;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;

/** What newer versions call the status effects, of which 1.8.9 has only numbers and other names. */
public final class EffectNames {
	/** By number, from 1 on. */
	private static final String[] NEWER = {"speed", "slowness", "haste", "mining_fatigue", "strength", "instant_health", "instant_damage",
			"jump_boost", "nausea", "regeneration", "resistance", "fire_resistance", "water_breathing", "invisibility", "blindness",
			"night_vision", "hunger", "weakness", "poison", "wither", "health_boost", "absorption", "saturation"};
	private static final Map<String, Integer> NUMBERS = new HashMap<>();

	static {
		for (int index = 0; index < NEWER.length; index++) {
			NUMBERS.put(NEWER[index], index + 1);
		}
	}

	private EffectNames() {
	}

	/** Those of 1.8.9 by their newer names, and those of mods. */
	public static List<String> all() {
		List<String> names = new ArrayList<>(Arrays.asList(NEWER));
		for (ResourceLocation id : Potion.getPotionLocations()) {
			if (Potion.getPotionFromResourceLocation(id.toString()).id > NEWER.length) {
				names.add(Fields.plain(id.toString()));
			}
		}
		return names;
	}

	/** The effect with that name, or null. */
	public static Potion find(final String name) {
		Integer number = NUMBERS.get(name);
		return number != null ? Potion.potionTypes[number] : Potion.getPotionFromResourceLocation(name);
	}
}
