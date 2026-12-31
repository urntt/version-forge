package com.urntt.version.mob;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** Where 26.4.1 lets mobs walk without a second thought ({@code WalkNodeEvaluator.getPathTypeStatic}). */
public final class Footing {
	private Footing() {
	}

	/** Whether {@code pos} is free, has a floor, and is not next to anything that a mob keeps away from. */
	public static boolean isSafe(final World world, final BlockPos pos) {
		if (!isFree(world, pos) || isFree(world, pos.down()) || isDangerous(world, pos.down())) {
			return false;
		}
		for (BlockPos neighbor : BlockPos.getAllInBoxMutable(pos.add(-1, -1, -1), pos.add(1, 1, 1))) {
			if ((neighbor.getX() != pos.getX() || neighbor.getZ() != pos.getZ()) && isDangerous(world, neighbor)) {
				return false;
			}
		}
		return true;
	}

	private static boolean isFree(final World world, final BlockPos pos) {
		return world.getBlockState(pos).getBlock().isPassable(world, pos) && !isDangerous(world, pos);
	}

	private static boolean isDangerous(final World world, final BlockPos pos) {
		Block block = world.getBlockState(pos).getBlock();
		Material material = block.getMaterial();
		return material == Material.water || material == Material.lava || material == Material.fire || block == Blocks.cactus;
	}
}
