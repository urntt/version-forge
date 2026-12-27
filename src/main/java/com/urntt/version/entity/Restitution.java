package com.urntt.version.entity;

import com.urntt.version.effect.NewerEffect;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

/** How 26.4.1's blocks throw back what lands on them ({@code Entity.restituteMovementAfterCollisions}). */
public final class Restitution {
	private static final double GRAVITY = 0.08;
	/** The gravity of dropped items, minecarts, boats, and the like. */
	private static final double LIGHT_GRAVITY = 0.04;
	private static final double DRAG = 0.98F;
	/** How much of what a living entity gets back others get. */
	private static final double LIFELESS_PART = 0.8F;

	private Restitution() {
	}

	/**
	 * Throws {@code entity} back up in the moment when it lands, or stops it if it sneaks or hardly fell.
	 *
	 * @param restitution how much of its speed the block gives back
	 * @return whether it bounces
	 */
	public static boolean bounce(final Entity entity, final double restitution) {
		boolean isLiving = entity instanceof EntityLivingBase;
		double gravity = isLiving ? GRAVITY * NewerEffect.fluidGravity((EntityLivingBase) entity) : LIGHT_GRAVITY;
		if (entity.isSneaking() || entity.motionY >= -gravity) {
			entity.motionY = 0.0;
			return false;
		}
		// Gravity and drag only count for the part of the tick before the landing.
		double part = (entity.posY - ((MoveStart) entity).version$startOfMoveY()) / entity.motionY;
		entity.motionY = (part * gravity - entity.motionY) * (1.0 + part * (DRAG - 1.0)) * (isLiving ? restitution : restitution * LIFELESS_PART);
		((Bouncing) entity).version$bounce();
		((Bouncing) entity).version$keepBounce();
		return true;
	}
}
