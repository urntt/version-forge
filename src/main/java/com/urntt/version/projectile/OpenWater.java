package com.urntt.version.projectile;

import com.urntt.version.feature.Features;
import java.util.Random;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.FishingHooks;

/**
 * {@link Features#OPEN_WATER}: the four layers from one below a bobber to two above it have to be nothing but still water, and
 * above that nothing but air and lily pads, for two blocks around ({@code FishingHook.calculateOpenWater}).
 */
public final class OpenWater {
	private static final int REACH = 2;
	private static final int LOWEST = -1;
	private static final int HIGHEST = 2;
	/** So that odd numbers of another mod cannot stop the game. */
	private static final int MOST_ROLLS = 1000;

	private enum Layer {
		AIR,
		WATER,
		MIXED
	}

	private OpenWater() {
	}

	public static boolean isWater(final World world, final BlockPos pos) {
		return world.getBlockState(pos).getBlock().getMaterial() == Material.water;
	}

	public static boolean isAround(final World world, final BlockPos bobber) {
		Layer below = Layer.MIXED;
		for (int y = LOWEST; y <= HIGHEST; y++) {
			Layer layer = layer(world, bobber.up(y));
			if (layer == Layer.MIXED || layer == Layer.AIR && below == Layer.MIXED || layer == Layer.WATER && below == Layer.AIR) {
				return false;
			}
			below = layer;
		}
		return true;
	}

	private static Layer layer(final World world, final BlockPos center) {
		Layer layer = null;
		for (BlockPos pos : BlockPos.getAllInBoxMutable(center.add(-REACH, 0, -REACH), center.add(REACH, 0, REACH))) {
			Layer here = at(world, pos);
			if (layer != null && layer != here) {
				return Layer.MIXED;
			}
			layer = here;
		}
		return layer;
	}

	private static Layer at(final World world, final BlockPos pos) {
		IBlockState state = world.getBlockState(pos);
		if (world.isAirBlock(pos) || state.getBlock() == Blocks.waterlily) {
			return Layer.AIR;
		}
		boolean isSource = state.getBlock().getMaterial() == Material.water && state.getBlock() instanceof BlockLiquid
				&& state.getValue(BlockLiquid.LEVEL) == 0;
		return isSource ? Layer.WATER : Layer.MIXED;
	}

	/** What Forge takes for anything but treasure, for a player with these levels of Luck of the Sea and Lure. */
	public static float rollWithoutTreasure(final Random random, final int luck, final int lure) {
		float roll = random.nextFloat();
		for (int i = 0; i < MOST_ROLLS && FishingHooks.getFishableCategory(roll, luck, lure) == FishingHooks.FishableCategory.TREASURE; i++) {
			roll = random.nextFloat();
		}
		return roll;
	}
}
