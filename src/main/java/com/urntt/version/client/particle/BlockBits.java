package com.urntt.version.client.particle;

import com.urntt.version.block.BlockShapes;
import com.urntt.version.feature.Features;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityDiggingFX;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/**
 * {@link Features#BREAK_PARTICLES}: the bits that a broken block bursts into in 26.4.1. They come from everywhere in its
 * shape, at least two in each direction, instead of from everywhere in the cube around it.
 */
public final class BlockBits {
	/** How far apart they are. */
	private static final double DISTANCE = 0.25;

	private BlockBits() {
	}

	/** @param pos where {@code state} is, or was until just now */
	public static void burst(final EffectRenderer particles, final World world, final BlockPos pos, final IBlockState state) {
		Block block = state.getBlock();
		if (block == Blocks.fire || block == Blocks.barrier) {
			return;
		}
		for (AxisAlignedBB box : BlockShapes.newer(world, pos, state).separateBoxes()) {
			burst(particles, world, pos, state, box);
		}
	}

	private static void burst(final EffectRenderer particles, final World world, final BlockPos pos, final IBlockState state,
			final AxisAlignedBB box) {
		double sizeX = Math.min(1.0, box.maxX - box.minX);
		double sizeY = Math.min(1.0, box.maxY - box.minY);
		double sizeZ = Math.min(1.0, box.maxZ - box.minZ);
		int countX = count(sizeX);
		int countY = count(sizeY);
		int countZ = count(sizeZ);
		for (int i = 0; i < countX * countY * countZ; i++) {
			double x = (i / (countY * countZ) + 0.5) / countX;
			double y = (i / countZ % countY + 0.5) / countY;
			double z = (i % countZ + 0.5) / countZ;
			particles.addEffect(new Bit(world, pos.getX() + box.minX + x * sizeX, pos.getY() + box.minY + y * sizeY,
					pos.getZ() + box.minZ + z * sizeZ, x - 0.5, y - 0.5, z - 0.5, state).setBlockPos(pos));
		}
	}

	private static int count(final double size) {
		return Math.max(2, (int) Math.ceil(size / DISTANCE));
	}

	/** Vanilla's, which only its package may make. */
	private static final class Bit extends EntityDiggingFX {
		private Bit(final World world, final double x, final double y, final double z, final double speedX, final double speedY,
				final double speedZ, final IBlockState state) {
			super(world, x, y, z, speedX, speedY, speedZ, state);
		}
	}
}
