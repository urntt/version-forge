package com.urntt.version.client.movement;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * The block that holds an entity up in 26.4.1 ({@code Entity.checkSupportingBlock}, {@code CollisionGetter.findSupportingBlock}):
 * of the blocks right below the box, the one whose center is closest to the feet. Vanilla has nothing like it and asks for
 * the block below the center instead.
 */
public final class SupportingBlock {
	/** How far below the box a block still holds it up. */
	private static final double REACH = 1.0E-6;
	/** How far below the feet the block that affects the movement is ({@code Entity.getBlockPosBelowThatAffectsMyMovement}). */
	private static final double DEPTH = 0.500001F;

	private BlockPos pos;
	/** Whether the last search found nothing, as on the head of a mob. */
	private boolean onNoBlock;

	/**
	 * Finds the block after {@code entity} moved by {@code x} and {@code z}. Whoever has just moved off the edge of a block
	 * was still stopped by it, so it counts once more.
	 */
	public void update(final Entity entity, final double x, final double z) {
		if (!entity.onGround) {
			this.pos = null;
			this.onNoBlock = false;
			return;
		}
		AxisAlignedBB box = entity.getEntityBoundingBox();
		AxisAlignedBB below = new AxisAlignedBB(box.minX, box.minY - REACH, box.minZ, box.maxX, box.minY, box.maxZ);
		this.pos = closest(entity, below);
		if (this.pos == null && !this.onNoBlock) {
			this.pos = closest(entity, below.offset(-x, 0.0, -z));
		}
		this.onNoBlock = this.pos == null;
	}

	/** Where the block is whose slipperiness and speed count for {@code entity}, half a block below the feet. */
	public BlockPos affecting(final Entity entity) {
		double x = this.pos == null ? entity.posX : this.pos.getX();
		double z = this.pos == null ? entity.posZ : this.pos.getZ();
		return new BlockPos(MathHelper.floor_double(x), MathHelper.floor_double(entity.posY - DEPTH), MathHelper.floor_double(z));
	}

	private static BlockPos closest(final Entity entity, final AxisAlignedBB area) {
		BlockPos closest = null;
		double closestDistance = Double.MAX_VALUE;
		// Fences and walls reach into the block above their own.
		BlockPos from = new BlockPos(area.minX, area.minY - 1.0, area.minZ);
		BlockPos to = new BlockPos(area.maxX, area.maxY, area.maxZ);
		for (BlockPos pos : BlockPos.getAllInBox(from, to)) {
			double distance = pos.distanceSqToCenter(entity.posX, entity.posY, entity.posZ);
			boolean closer = distance < closestDistance || distance == closestDistance && pos.compareTo(closest) > 0;
			if (closer && isInside(entity, area, pos)) {
				closest = pos;
				closestDistance = distance;
			}
		}
		return closest;
	}

	private static boolean isInside(final Entity entity, final AxisAlignedBB area, final BlockPos pos) {
		World world = entity.worldObj;
		IBlockState state = world.getBlockState(pos);
		List<AxisAlignedBB> boxes = new ArrayList<>();
		state.getBlock().addCollisionBoxesToList(world, pos, state, area, boxes, entity);
		return !boxes.isEmpty();
	}
}
