package com.urntt.version.data;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** What a {@link Condition} is about: an entity, or a block that a tool was used on, and where distances are measured from. */
public final class Situation {
	private static final double HALF = 0.5;

	final World world;
	final Vec3 origin;
	/** May be null. */
	final Entity self;
	/** What is or was at the origin, or null. */
	final IBlockState block;
	/** May be null. */
	final ItemStack tool;

	private Situation(final World world, final Vec3 origin, final Entity self, final IBlockState block, final ItemStack tool) {
		this.world = world;
		this.origin = origin;
		this.self = self;
		this.block = block;
		this.tool = tool;
	}

	/** About {@code entity}, as seen by {@code viewer}, who may be the same. */
	public static Situation about(final Entity entity, final Entity viewer) {
		return new Situation(viewer.worldObj, viewer.getPositionVector(), entity, null, null);
	}

	/** About a block that {@code player} uses {@code tool} on. */
	public static Situation at(final BlockPos pos, final IBlockState state, final Entity player, final ItemStack tool) {
		return new Situation(player.worldObj, new Vec3(pos.getX() + HALF, pos.getY() + HALF, pos.getZ() + HALF), player, state, tool);
	}
}
