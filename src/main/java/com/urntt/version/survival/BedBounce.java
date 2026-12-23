package com.urntt.version.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.entity.Bouncing;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;

/**
 * {@link Features#BED_BOUNCE} ({@code Entity.restituteMovementAfterCollisions}). Dropped items do not bounce, as they do not
 * from slime blocks in 1.8.9.
 */
public final class BedBounce {
	private static final double GRAVITY = 0.08;
	private static final double DRAG = 0.98F;
	/** How much of its speed a bed gives back. */
	private static final double RESTITUTION = 0.75F;

	private BedBounce() {
	}

	/**
	 * When {@code entity} lands on a bed.
	 *
	 * @param moved how far it still got down, which is negative
	 * @return whether it bounces
	 */
	public static boolean bounce(final Entity entity, final double moved) {
		// The client of a player moves them.
		if (VersionRules.version(Features.BED_BOUNCE, entity) != GameVersion.V26_4_1 || !(entity instanceof EntityLivingBase)
				|| entity instanceof EntityPlayerMP || entity.isSneaking() || entity.motionY >= -GRAVITY) {
			return false;
		}
		// Gravity and drag only count for the part of the tick before the landing.
		double part = moved / entity.motionY;
		entity.motionY = (part * GRAVITY - entity.motionY) * (1.0 + part * (DRAG - 1.0)) * RESTITUTION;
		((Bouncing) entity).version$bounce();
		return true;
	}
}
