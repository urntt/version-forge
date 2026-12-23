package com.urntt.version.client.movement;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;

/**
 * How 26.4.1 pushes the local player out of blocks ({@code LocalPlayer.moveTowardsClosestSpace}): only blocks the player's own
 * box reaches into count. Vanilla also looks at one above a crouching player who stands on a slab, which would push them out
 * of every gap that is just high enough.
 */
public final class ClosestSpace {
	private static final EnumFacing[] DIRECTIONS = {EnumFacing.WEST, EnumFacing.EAST, EnumFacing.NORTH, EnumFacing.SOUTH};
	private static final double SPEED = 0.1;
	private static final double MARGIN = 1.0E-7;

	private ClosestSpace() {
	}

	/** Pushes the player away from the block that the corner of their box at {@code x} and {@code z} is in. */
	public static void push(final EntityPlayerSP player, final double x, final double z) {
		BlockPos pos = new BlockPos(x, player.posY, z);
		if (!isFilled(player, pos)) {
			return;
		}
		EnumFacing closest = null;
		double shortest = Double.MAX_VALUE;
		for (EnumFacing direction : DIRECTIONS) {
			double inside = direction.getAxis() == EnumFacing.Axis.X ? x - pos.getX() : z - pos.getZ();
			double distance = direction.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? 1.0 - inside : inside;
			if (distance < shortest && !isFilled(player, pos.offset(direction))) {
				shortest = distance;
				closest = direction;
			}
		}
		if (closest != null && closest.getAxis() == EnumFacing.Axis.X) {
			player.motionX = SPEED * closest.getFrontOffsetX();
		} else if (closest != null) {
			player.motionZ = SPEED * closest.getFrontOffsetZ();
		}
	}

	/** Whether a whole block is anywhere at the player's height above or below {@code pos}. */
	private static boolean isFilled(final EntityPlayerSP player, final BlockPos pos) {
		AxisAlignedBB box = player.getEntityBoundingBox();
		int top = MathHelper.floor_double(box.maxY - MARGIN);
		for (int y = MathHelper.floor_double(box.minY + MARGIN); y <= top; y++) {
			if (player.worldObj.getBlockState(new BlockPos(pos.getX(), y, pos.getZ())).getBlock().isVisuallyOpaque()) {
				return true;
			}
		}
		return false;
	}
}
