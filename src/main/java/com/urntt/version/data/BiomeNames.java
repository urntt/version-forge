package com.urntt.version.data;

import com.urntt.version.command.parse.CommandReader;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.world.biome.BiomeGenBase;

/** What newer versions call the biomes of 1.8.9. For those that are gone, it is the last name they had. */
public final class BiomeNames {
	/** By the id, which a biome with more hills or trees has 128 higher. */
	private static final Map<Integer, String> NEWER = new HashMap<>();

	static {
		name(0, "ocean", "plains", "desert", "windswept_hills", "forest", "taiga", "swamp", "river", "nether_wastes", "the_end", "frozen_ocean",
				"frozen_river", "snowy_plains", "snowy_mountains", "mushroom_fields", "mushroom_field_shore", "beach", "desert_hills",
				"wooded_hills", "taiga_hills", "mountain_edge", "jungle", "jungle_hills", "sparse_jungle", "deep_ocean", "stony_shore",
				"snowy_beach", "birch_forest", "birch_forest_hills", "dark_forest", "snowy_taiga", "snowy_taiga_hills",
				"old_growth_pine_taiga", "giant_tree_taiga_hills", "windswept_forest", "savanna", "savanna_plateau", "badlands",
				"wooded_badlands", "badlands_plateau");
		name(129, "sunflower_plains", "desert_lakes", "windswept_gravelly_hills", "flower_forest", "taiga_mountains", "swamp_hills");
		name(140, "ice_spikes");
		name(149, "modified_jungle");
		name(151, "modified_jungle_edge");
		name(155, "old_growth_birch_forest", "tall_birch_hills", "dark_forest_hills", "snowy_taiga_mountains");
		name(160, "old_growth_spruce_taiga", "giant_spruce_taiga_hills", "modified_gravelly_mountains", "windswept_savanna",
				"shattered_savanna_plateau", "eroded_badlands", "modified_wooded_badlands_plateau", "modified_badlands_plateau");
	}

	private BiomeNames() {
	}

	private static void name(final int first, final String... names) {
		for (int index = 0; index < names.length; index++) {
			NEWER.put(first + index, names[index]);
		}
	}

	/** The name without a namespace. That of another mod's biome is made from what it is called. */
	public static String of(final BiomeGenBase biome) {
		String newer = NEWER.get(biome.biomeID);
		return newer != null ? newer : biome.biomeName.toLowerCase(Locale.ROOT).replace(' ', '_');
	}

	/** Reads the name of a biome in a command. */
	public static BiomeGenBase read(final CommandReader reader) throws CommandException {
		int start = reader.place();
		String name = reader.name(BiomeNames::all);
		BiomeGenBase biome = find(name);
		if (biome == null) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.biome", name);
		}
		return biome;
	}

	private static List<String> all() {
		return Arrays.stream(BiomeGenBase.getBiomeGenArray()).filter(Objects::nonNull).map(BiomeNames::of).sorted().collect(Collectors.toList());
	}

	/** The biome with that name, or null. */
	public static BiomeGenBase find(final String name) {
		for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
			if (biome != null && of(biome).equals(name)) {
				return biome;
			}
		}
		return null;
	}
}
