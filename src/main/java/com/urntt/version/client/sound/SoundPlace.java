package com.urntt.version.client.sound;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockWall;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.audio.ISound;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** Where a sound is played, and what is there that can have made it: 1.8.9's sounds do not say. */
final class SoundPlace {
	/** Servers tell of an entity's movement up to a few ticks after its sounds. */
	private static final double REACH = 2.0;
	/** The fraction of a block that the server's positions are in. */
	private static final double SERVER_UNIT = 32.0;
	/** How far below an entity's feet the block is that sounds under them ({@code Entity.moveEntity}). */
	private static final double UNDER_FEET = 0.2;

	private final World world;
	private final double x;
	private final double y;
	private final double z;

	SoundPlace(final World world, final ISound sound) {
		this.world = world;
		this.x = sound.getXPosF();
		this.y = sound.getYPosF();
		this.z = sound.getZPosF();
	}

	World world() {
		return this.world;
	}

	IBlockState block() {
		return this.world.getBlockState(new BlockPos(this.x, this.y, this.z));
	}

	/** The block below {@link #block()}. */
	IBlockState blockBelow() {
		return this.world.getBlockState(new BlockPos(this.x, this.y, this.z).down());
	}

	/** The block that sounds under the feet of an entity here. */
	IBlockState ground() {
		BlockPos pos = new BlockPos(this.x, this.y - UNDER_FEET, this.z);
		IBlockState ground = this.world.getBlockState(pos);
		if (this.world.getBlockState(pos.up()).getBlock() == Blocks.snow_layer) {
			return this.world.getBlockState(pos.up());
		}
		if (ground.getBlock().getMaterial() == Material.air) {
			IBlockState below = this.world.getBlockState(pos.down());
			Block block = below.getBlock();
			if (block instanceof BlockFence || block instanceof BlockWall || block instanceof BlockFenceGate) {
				return below;
			}
		}
		return ground;
	}

	/** The nearest entity of this kind, which is the one that sounds if one of them does, or {@code null}. */
	<T extends Entity> T nearest(final Class<T> kind) {
		T nearest = null;
		double least = REACH * REACH;
		AxisAlignedBB around = new AxisAlignedBB(this.x, this.y, this.z, this.x, this.y, this.z).expand(REACH, REACH, REACH);
		for (T entity : this.world.getEntitiesWithinAABB(kind, around)) {
			// The client moves entities to where the server says they are within some ticks.
			double distance = Math.min(entity.getDistanceSq(this.x, this.y, this.z), square(entity.serverPosX / SERVER_UNIT - this.x,
					entity.serverPosY / SERVER_UNIT - this.y, entity.serverPosZ / SERVER_UNIT - this.z));
			if (distance <= least) {
				nearest = entity;
				least = distance;
			}
		}
		return nearest;
	}

	private static double square(final double dx, final double dy, final double dz) {
		return dx * dx + dy * dy + dz * dz;
	}
}
