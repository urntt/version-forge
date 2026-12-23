package com.urntt.version.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;

/**
 * How blocks stop a player whose {@link Features#COLLISION_ORDER} or {@link Features#STEP_UP} does not follow 1.8.9. The
 * rules are those of {@code Entity.collide} in 26.4.1 and of {@code Entity.move} in 1.7.10; the boxes to collide with are
 * 1.8.9's. The two features combine freely, so 1.8.9's own way of stepping up is here too, for the newer order.
 */
public final class PlayerCollision {
	/** How much lower than 1.8.9's players those of 1.7.10 stepped: 0.5 blocks instead of 0.6. */
	private static final float LOWER_STEP_1_7_10 = 0.1F;
	/** How far below a player on the ground 26.4.1 also looks for blocks to step onto. */
	private static final double BELOW_GROUND = 1.0E-5;

	private final Entity player;
	private final AxisAlignedBB start;
	private final Vec3 movement;
	private final boolean largerAxisFirst;

	private PlayerCollision(final Entity player, final Vec3 movement) {
		this.player = player;
		this.start = player.getEntityBoundingBox();
		this.movement = movement;
		this.largerAxisFirst = VersionRules.version(Features.COLLISION_ORDER, player) == GameVersion.V26_4_1;
	}

	/** Whether {@code entity} is a player who does not collide the way 1.8.9 does it. */
	public static boolean applies(final Entity entity) {
		return entity instanceof EntityPlayer && (VersionRules.version(Features.COLLISION_ORDER, entity) != GameVersion.VANILLA
				|| VersionRules.version(Features.STEP_UP, entity) != GameVersion.VANILLA);
	}

	/**
	 * What is left of the player's {@code movement} after collisions and stepping up.
	 *
	 * @param colliders the boxes in the way of the plain movement
	 */
	public static Vec3 collide(final Entity player, final Vec3 movement, final List<AxisAlignedBB> colliders) {
		return new PlayerCollision(player, movement).collide(colliders);
	}

	private Vec3 collide(final List<AxisAlignedBB> colliders) {
		Path plain = new Path(this.start, colliders);
		plain.rise(this.movement.yCoord);
		plain.moveSideways();
		boolean landed = this.movement.yCoord < 0.0 && plain.y != this.movement.yCoord;
		boolean stopped = plain.x != this.movement.xCoord || plain.z != this.movement.zCoord;
		if (this.player.stepHeight <= 0.0F || !landed && !this.player.onGround || !stopped) {
			return new Vec3(plain.x, plain.y, plain.z);
		}
		Path stepped;
		switch (VersionRules.version(Features.STEP_UP, this.player)) {
			case V26_4_1:
				stepped = this.stepOntoTops(plain, landed);
				break;
			case V1_7_10:
				stepped = this.stepByHalfABlock();
				break;
			default:
				stepped = this.stepFromStart();
				break;
		}
		return stepped != null && stepped.isFartherThan(plain)
				// Not the sum of the ways up and down, whose rounding could leave the feet inside of the block.
				? new Vec3(stepped.x, stepped.box.minY - this.start.minY, stepped.z)
				: new Vec3(plain.x, plain.y, plain.z);
	}

	/**
	 * 26.4.1's way: from where the player lands, the bottoms and tops of the boxes around are tried as the height to rise to,
	 * the lowest first, and the first that gets the player farther than the plain movement wins.
	 */
	private Path stepOntoTops(final Path plain, final boolean landed) {
		AxisAlignedBB ground = landed ? this.start.offset(0.0, plain.y, 0.0) : this.start;
		AxisAlignedBB reach = ground.addCoord(this.movement.xCoord, this.player.stepHeight, this.movement.zCoord);
		List<AxisAlignedBB> colliders = this.colliders(landed ? reach : reach.addCoord(0.0, -BELOW_GROUND, 0.0));
		SortedSet<Double> rises = new TreeSet<>();
		for (AxisAlignedBB collider : colliders) {
			rises.add(collider.minY - ground.minY);
			rises.add(collider.maxY - ground.minY);
		}
		for (double rise : rises) {
			if (rise >= 0.0 && rise != plain.y && rise <= this.player.stepHeight) {
				Path stepped = new Path(ground, colliders);
				stepped.rise(rise);
				stepped.moveSideways();
				if (stepped.isFartherThan(plain)) {
					return stepped;
				}
			}
		}
		return null;
	}

	/**
	 * 1.8.9's way: from where the player was before the movement, the box rises by the step height, once as far as the box
	 * stretched along the movement can and once as far as the box itself can, moves sideways, and comes down again. The one
	 * that gets farther wins.
	 */
	private Path stepFromStart() {
		float height = this.player.stepHeight;
		List<AxisAlignedBB> colliders = this.colliders(this.start.addCoord(this.movement.xCoord, height, this.movement.zCoord));
		Path stretched = new Path(this.start, colliders);
		stretched.riseWith(this.start.addCoord(this.movement.xCoord, 0.0, this.movement.zCoord), height);
		stretched.moveSideways();
		Path own = new Path(this.start, colliders);
		own.rise(height);
		own.moveSideways();
		Path farther = stretched.isFartherThan(own) ? stretched : own;
		farther.rise(-farther.y);
		return farther;
	}

	/** 1.7.10's way: by 0.5 blocks, only as far as the box itself can rise, and down again by the whole height. */
	private Path stepByHalfABlock() {
		float height = this.player.stepHeight - LOWER_STEP_1_7_10;
		Path stepped = new Path(this.start,
				this.colliders(this.start.addCoord(this.movement.xCoord, height, this.movement.zCoord)));
		stepped.rise(height);
		stepped.moveSideways();
		stepped.rise(-height);
		return stepped;
	}

	private List<AxisAlignedBB> colliders(final AxisAlignedBB reach) {
		return this.player.worldObj.getCollidingBoundingBoxes(this.player, reach);
	}

	/** The box on its way along the axes, one after the other, and how far it got along each. */
	private final class Path {
		private final List<AxisAlignedBB> colliders;
		private AxisAlignedBB box;
		private double x;
		private double y;
		private double z;

		private Path(final AxisAlignedBB box, final List<AxisAlignedBB> colliders) {
			this.box = box;
			this.colliders = colliders;
		}

		/** Moves up, or down if {@code distance} is negative. */
		private void rise(final double distance) {
			this.riseWith(this.box, distance);
		}

		/** Moves up as far as {@code other} could. */
		private void riseWith(final AxisAlignedBB other, final double distance) {
			double left = distance;
			for (AxisAlignedBB collider : this.colliders) {
				left = collider.calculateYOffset(other, left);
			}
			this.y = left;
			this.box = this.box.offset(0.0, left, 0.0);
		}

		private void moveSideways() {
			Vec3 movement = PlayerCollision.this.movement;
			if (PlayerCollision.this.largerAxisFirst && Math.abs(movement.xCoord) < Math.abs(movement.zCoord)) {
				this.moveZ(movement.zCoord);
				this.moveX(movement.xCoord);
			} else {
				this.moveX(movement.xCoord);
				this.moveZ(movement.zCoord);
			}
		}

		private void moveX(final double distance) {
			this.x = distance;
			for (AxisAlignedBB collider : this.colliders) {
				this.x = collider.calculateXOffset(this.box, this.x);
			}
			this.box = this.box.offset(this.x, 0.0, 0.0);
		}

		private void moveZ(final double distance) {
			this.z = distance;
			for (AxisAlignedBB collider : this.colliders) {
				this.z = collider.calculateZOffset(this.box, this.z);
			}
			this.box = this.box.offset(0.0, 0.0, this.z);
		}

		private boolean isFartherThan(final Path other) {
			return this.x * this.x + this.z * this.z > other.x * other.x + other.z * other.z;
		}
	}
}
