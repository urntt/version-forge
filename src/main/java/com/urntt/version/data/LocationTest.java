package com.urntt.version.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.urntt.version.command.Structure;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** What a data pack says about a place ({@code LocationPredicate}). */
@FunctionalInterface
public interface LocationTest {
	/** The names of 1.8.9's dimensions since 1.16. */
	Map<String, Integer> DIMENSIONS = dimensions();

	boolean test(World world, Vec3 place);

	static Map<String, Integer> dimensions() {
		Map<String, Integer> dimensions = new HashMap<>();
		dimensions.put("overworld", 0);
		dimensions.put("the_nether", -1);
		dimensions.put("the_end", 1);
		return dimensions;
	}

	/** @throws JsonParseException if there is no such dimension; other mods' have their number as a name */
	static int dimension(final String name) {
		Integer dimension = DIMENSIONS.get(Fields.plain(name));
		if (dimension != null) {
			return dimension;
		}
		try {
			return Integer.parseInt(name);
		} catch (NumberFormatException e) {
			throw new JsonParseException("1.8.9 has no dimension " + name, e);
		}
	}

	/** Any of the blocks with values of its properties; both may be null. */
	static Predicate<IBlockState> parseBlock(final JsonElement blocks, final JsonElement state) {
		Predicate<Block> kind = BlockTests.parse(blocks);
		Predicate<IBlockState> values = BlockTests.parseState(state);
		return found -> kind.test(found.getBlock()) && values.test(found);
	}

	static LocationTest parse(final JsonElement json) {
		if (json == null) {
			return (world, place) -> true;
		}
		Fields fields = Fields.of(json);
		List<LocationTest> all = new ArrayList<>();
		if (fields.has("position")) {
			Fields position = Fields.of(fields.take("position"));
			Range x = Range.parse(position.take("x"));
			Range y = Range.parse(position.take("y"));
			Range z = Range.parse(position.take("z"));
			position.end();
			all.add((world, place) -> x.contains(place.xCoord) && y.contains(place.yCoord) && z.contains(place.zCoord));
		}
		if (fields.has("dimension")) {
			int dimension = dimension(fields.text("dimension", null));
			all.add((world, place) -> world.provider.getDimensionId() == dimension);
		}
		if (fields.has("biomes")) {
			List<String> biomes = Fields.names(fields.take("biomes"));
			for (String biome : biomes) {
				if (BiomeNames.find(biome) == null) {
					throw new JsonParseException("1.8.9 has no biome " + biome);
				}
			}
			all.add((world, place) -> biomes.contains(BiomeNames.of(world.getBiomeGenForCoords(new BlockPos(place)))));
		}
		if (fields.has("structures")) {
			List<Structure> structures = new ArrayList<>();
			for (String name : Fields.names(fields.take("structures"))) {
				structures.add(Structure.byId(name).orElseThrow(() -> new JsonParseException("1.8.9 has no structure " + name)));
			}
			all.add((world, place) -> world instanceof WorldServer
					&& structures.stream().anyMatch(structure -> structure.contains((WorldServer) world, new BlockPos(place))));
		}
		if (fields.has("block")) {
			Fields block = Fields.of(fields.take("block"));
			Predicate<IBlockState> found = parseBlock(block.take("blocks"), block.take("state"));
			block.end();
			all.add((world, place) -> found.test(world.getBlockState(new BlockPos(place))));
		}
		if (fields.has("light")) {
			Fields light = Fields.of(fields.take("light"));
			Range level = Range.parse(light.take("light"));
			light.end();
			all.add((world, place) -> level.contains(world.getLightFromNeighbors(new BlockPos(place))));
		}
		if (fields.has("can_see_sky")) {
			boolean isUnderSky = fields.flag("can_see_sky", false);
			all.add((world, place) -> world.canSeeSky(new BlockPos(place)) == isUnderSky);
		}
		fields.end();
		return (world, place) -> all.stream().allMatch(test -> test.test(world, place));
	}
}
