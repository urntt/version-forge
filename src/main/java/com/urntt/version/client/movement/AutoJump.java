package com.urntt.version.client.movement;

import com.urntt.version.client.option.NewerOption;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.potion.Potion;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * {@link NewerOption#AUTO_JUMP}: decides after each movement of the local player whether to jump in the next tick, because a
 * block that is too high to step on is ahead ({@code LocalPlayer.updateAutoJump}).
 */
public final class AutoJump {
	/** Slower movements than this, squared, do not tell where the player wants to go. */
	private static final float LEAST_MOVEMENT = 0.001F;
	/** How far the player may walk away from where they look, as the cosine of the angle. */
	private static final float LEAST_FORWARDS = -0.15F;
	private static final float LOOK_AHEAD_TICKS = 7.0F;
	private static final double JUMP_HEIGHT = 1.2F;
	private static final double HEIGHT_PER_BOOST = 0.75;
	/** What is lower than this above the player's feet is no obstacle. */
	private static final double KNEES = 0.51F;
	private static final float RADIANS = (float) (Math.PI / 180.0);

	private boolean isPlanned;

	/** Answers with whether the player jumps in this tick. */
	public boolean poll() {
		boolean wasPlanned = this.isPlanned;
		this.isPlanned = false;
		return wasPlanned;
	}

	/** Called when {@code player} has moved by {@code x} and {@code z}. */
	public void update(final EntityPlayerSP player, final double x, final double z) {
		boolean isMoving = player.movementInput.moveForward != 0.0F || player.movementInput.moveStrafe != 0.0F;
		if (NewerOption.AUTO_JUMP.isOn() && !this.isPlanned && player.onGround && !player.movementInput.sneak && !player.isRiding() && isMoving) {
			this.isPlanned = isBlocked(player, x, z);
		}
	}

	private static boolean isBlocked(final EntityPlayerSP player, final double x, final double z) {
		double speed = player.getAIMoveSpeed();
		Vec3 way = new Vec3(x, 0.0, z);
		if (way.xCoord * way.xCoord + way.zCoord * way.zCoord <= LEAST_MOVEMENT) {
			way = wantedWay(player, speed);
		}
		double length = way.lengthVector();
		Vec3 direction = new Vec3(way.xCoord / length, 0.0, way.zCoord / length);
		float yaw = player.rotationYaw * RADIANS;
		double forwards = (direction.zCoord * MathHelper.cos(yaw) - direction.xCoord * MathHelper.sin(yaw))
				* MathHelper.cos(player.rotationPitch * RADIANS);
		if (forwards < LEAST_FORWARDS || length * length <= LEAST_MOVEMENT) {
			return false;
		}

		World world = player.worldObj;
		BlockPos ceiling = new BlockPos(player.posX, player.getEntityBoundingBox().maxY, player.posZ);
		if (top(world, ceiling) != null || top(world, ceiling.up()) != null) {
			return false;
		}
		double jumpHeight = JUMP_HEIGHT;
		if (player.isPotionActive(Potion.jump)) {
			jumpHeight += (player.getActivePotionEffect(Potion.jump).getAmplifier() + 1) * HEIGHT_PER_BOOST;
		}
		AxisAlignedBB obstacle = findObstacle(player, x, z, direction, Math.max(speed * LOOK_AHEAD_TICKS, length));
		if (obstacle == null) {
			return false;
		}
		double height = obstacle.maxY;
		BlockPos block = new BlockPos((obstacle.minX + obstacle.maxX) / 2.0, (obstacle.minY + obstacle.maxY) / 2.0, (obstacle.minZ + obstacle.maxZ) / 2.0);
		for (int step = 1; step < jumpHeight; step++) {
			Double above = top(world, block.up(step));
			if (above != null) {
				height = above;
				if (height - player.posY > jumpHeight) {
					return false;
				}
			}
			if (step > 1 && top(world, ceiling.up(step)) != null) {
				return false;
			}
		}
		return height - player.posY <= jumpHeight;
	}

	/** How far the keys would move the player. Vanilla has already made them smaller, for example while the player eats. */
	private static Vec3 wantedWay(final EntityPlayerSP player, final double speed) {
		double strafe = Math.signum(player.movementInput.moveStrafe);
		double forward = Math.signum(player.movementInput.moveForward);
		double part = speed / Math.sqrt(strafe * strafe + forward * forward);
		float sin = MathHelper.sin(player.rotationYaw * RADIANS);
		float cos = MathHelper.cos(player.rotationYaw * RADIANS);
		return new Vec3((strafe * cos - forward * sin) * part, 0.0, (forward * cos + strafe * sin) * part);
	}

	/** The first box that is in the way of the player's left or right side. */
	private static AxisAlignedBB findObstacle(final EntityPlayerSP player, final double x, final double z, final Vec3 direction, final double distance) {
		double endX = player.posX + x + direction.xCoord * distance;
		double endZ = player.posZ + z + direction.zCoord * distance;
		double feet = player.posY;
		double width = player.width;
		List<AxisAlignedBB> sides = new ArrayList<>();
		for (double side : new double[] {-width / 2.0, width / 2.0}) {
			double sideX = -direction.zCoord * side;
			double sideZ = direction.xCoord * side;
			sides.add(new AxisAlignedBB(player.posX + sideX, feet + KNEES, player.posZ + sideZ, endX + sideX, feet + KNEES, endZ + sideZ));
		}
		AxisAlignedBB area = new AxisAlignedBB(player.posX, feet, player.posZ, endX, feet + player.height, endZ).expand(width, 0.0, width);
		return player.worldObj.getCollidingBoundingBoxes(player, area).stream()
				.filter(box -> sides.stream().anyMatch(box::intersectsWith)).findFirst().orElse(null);
	}

	/** How high the block at {@code pos} reaches, or null if nothing collides with it. */
	private static Double top(final World world, final BlockPos pos) {
		IBlockState state = world.getBlockState(pos);
		AxisAlignedBB box = state.getBlock().getCollisionBoundingBox(world, pos, state);
		return box == null ? null : Double.valueOf(box.maxY);
	}
}
