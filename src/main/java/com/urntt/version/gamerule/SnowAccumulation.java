package com.urntt.version.gamerule;

import net.minecraft.block.BlockSnow;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.WorldServer;

/** Lets falling snow pile up, for {@link NewerGameRule#SNOW_ACCUMULATION_HEIGHT}. */
public final class SnowAccumulation {
	private static final int LAYERS_IN_BLOCK = 8;
	/** Snow settles only where blocks give off less light than this, as in {@code World.canSnowAtBody}. */
	private static final int BRIGHTNESS_LIMIT = 10;

	private SnowAccumulation() {
	}

	/**
	 * Adds a layer to the snow at {@code pos} if it is cold enough and fewer than {@code height} lie there.
	 *
	 * @return whether there is snow at {@code pos}, so no first layer fits
	 */
	public static boolean addLayer(final WorldServer world, final BlockPos pos, final int height) {
		IBlockState snow = world.getBlockState(pos);
		if (snow.getBlock() != Blocks.snow_layer) {
			return false;
		}
		int layers = snow.getValue(BlockSnow.LAYERS);
		if (layers < Math.min(height, LAYERS_IN_BLOCK) && world.canSnowAt(pos, false)
				&& world.getLightFor(EnumSkyBlock.BLOCK, pos) < BRIGHTNESS_LIMIT) {
			world.setBlockState(pos, snow.withProperty(BlockSnow.LAYERS, layers + 1));
			lift(world, pos);
		}
		return true;
	}

	/** Moves whatever stood on the snow up to its new surface. */
	private static void lift(final WorldServer world, final BlockPos pos) {
		AxisAlignedBB snow = Blocks.snow_layer.getCollisionBoundingBox(world, pos, world.getBlockState(pos));
		if (snow == null) {
			return;
		}
		for (Entity entity : world.getEntitiesWithinAABBExcludingEntity(null, snow)) {
			if (entity.getEntityBoundingBox().minY < snow.maxY) {
				entity.setPositionAndUpdate(entity.posX, snow.maxY, entity.posZ);
			}
		}
	}
}
