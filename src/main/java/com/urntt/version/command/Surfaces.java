package com.urntt.version.command;

import com.urntt.version.world.WorldHeights;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** What counts as the top of the world, for {@code /execute positioned over}. */
final class Surfaces {
	private static final Map<String, Predicate<Block>> KINDS = new LinkedHashMap<>();

	static {
		Predicate<Block> stops = block -> block.getMaterial().blocksMovement() || block.getMaterial().isLiquid();
		KINDS.put("world_surface", block -> block.getMaterial() != Material.air);
		KINDS.put("motion_blocking", stops);
		KINDS.put("motion_blocking_no_leaves", stops.and(block -> block.getMaterial() != Material.leaves));
		KINDS.put("ocean_floor", block -> block.getMaterial().blocksMovement());
	}

	private Surfaces() {
	}

	static String[] names() {
		return KINDS.keySet().toArray(new String[0]);
	}

	/** The first free height above the highest block that counts, or the lowest one of the world if there is none. */
	static int height(final World world, final BlockPos column, final String kind) {
		Predicate<Block> counts = KINDS.get(kind);
		int bottom = WorldHeights.bottom(world);
		for (int y = WorldHeights.top(world) - 1; y >= bottom; y--) {
			if (counts.test(world.getBlockState(new BlockPos(column.getX(), y, column.getZ())).getBlock())) {
				return y + 1;
			}
		}
		return bottom;
	}
}
