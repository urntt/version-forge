package com.urntt.version.mob;

import com.urntt.version.feature.Features;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IRangedAttackMob;
import net.minecraft.world.EnumDifficulty;

/**
 * {@link Features#SKELETON_FIGHT}: how a mob of 26.4.1 fights with a bow ({@code RangedBowAttackGoal}). It walks around its
 * target, draws the bow for a second, and always shoots with full power.
 */
public final class BowFight {
	private static final int NOT_DRAWING = -1;
	private static final int DRAW_TICKS = 20;
	private static final int BREAK_TICKS = 40;
	private static final int HARD_BREAK_TICKS = 20;
	/** For how long the mob has to see its target before it stops going there. */
	private static final int NOTICE_TICKS = 20;
	/** For how long it goes on without seeing its target. */
	private static final int PATIENCE_TICKS = 60;
	/** How often it thinks about which way to walk, and how likely it changes its mind. */
	private static final int WAY_TICKS = 20;
	private static final double CHANGE_CHANCE = 0.3;
	/** From which parts of the square of its reach on it comes closer, and up to which it backs off. */
	private static final float FAR = 0.75F;
	private static final float NEAR = 0.25F;
	private static final float PACE = 0.5F;
	private static final float TURN = 30.0F;
	private static final float FULL_POWER = 1.0F;

	private final EntityLiving mob;
	private final double speed;
	private final float reachSquared;
	private int breakTicks = -1;
	private int seenTicks;
	private int drawTicks = NOT_DRAWING;
	private int wayTicks = -1;
	private boolean isClockwise;
	private boolean isBackingOff;

	/** @param mob one that can shoot */
	public BowFight(final EntityLiving mob, final double speed, final float reachSquared) {
		this.mob = mob;
		this.speed = speed;
		this.reachSquared = reachSquared;
	}

	/** Ends the fight. The next one starts with the way that this one ended with. */
	public void stop() {
		this.seenTicks = 0;
		this.breakTicks = -1;
		this.drawTicks = NOT_DRAWING;
	}

	/** One tick of the fight against {@code target}. */
	public void update(final EntityLivingBase target) {
		double distanceSquared = this.mob.getDistanceSq(target.posX, target.posY, target.posZ);
		boolean isVisible = this.mob.getEntitySenses().canSee(target);
		if (isVisible != this.seenTicks > 0) {
			this.seenTicks = 0;
		}
		this.seenTicks += isVisible ? 1 : -1;
		this.move(target, distanceSquared);
		this.shoot(target, isVisible);
	}

	private void move(final EntityLivingBase target, final double distanceSquared) {
		if (distanceSquared <= this.reachSquared && this.seenTicks >= NOTICE_TICKS) {
			this.mob.getNavigator().clearPathEntity();
			this.wayTicks++;
		} else {
			this.mob.getNavigator().tryMoveToEntityLiving(target, this.speed);
			this.wayTicks = -1;
		}
		if (this.wayTicks >= WAY_TICKS) {
			this.isClockwise ^= this.mob.getRNG().nextFloat() < CHANGE_CHANCE;
			this.isBackingOff ^= this.mob.getRNG().nextFloat() < CHANGE_CHANCE;
			this.wayTicks = 0;
		}
		if (this.wayTicks < 0) {
			this.mob.getLookHelper().setLookPositionWithEntity(target, TURN, TURN);
			return;
		}
		if (distanceSquared > this.reachSquared * FAR) {
			this.isBackingOff = false;
		} else if (distanceSquared < this.reachSquared * NEAR) {
			this.isBackingOff = true;
		}
		((Strafing) this.mob.getMoveHelper()).version$strafe(this.isBackingOff ? -PACE : PACE, this.isClockwise ? PACE : -PACE);
		this.mob.faceEntity(target, TURN, TURN);
	}

	private void shoot(final EntityLivingBase target, final boolean isVisible) {
		if (this.drawTicks == NOT_DRAWING) {
			if (--this.breakTicks <= 0 && this.seenTicks >= -PATIENCE_TICKS) {
				this.drawTicks = 0;
			}
			return;
		}
		this.drawTicks++;
		if (!isVisible && this.seenTicks < -PATIENCE_TICKS) {
			this.drawTicks = NOT_DRAWING;
		} else if (isVisible && this.drawTicks >= DRAW_TICKS) {
			this.drawTicks = NOT_DRAWING;
			((IRangedAttackMob) this.mob).attackEntityWithRangedAttack(target, FULL_POWER);
			this.breakTicks = this.mob.worldObj.getDifficulty() == EnumDifficulty.HARD ? HARD_BREAK_TICKS : BREAK_TICKS;
		}
	}
}
