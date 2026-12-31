package com.urntt.version.potion;

import com.urntt.version.feature.Features;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

/**
 * {@link Features#SPLASH_POTIONS}: whom a breaking bottle reaches, and how well ({@code ThrownSplashPotion.onHitAsPotion}).
 * 26.4.1 measures from box to box where the bottle breaks; 1.8.9 from feet to feet where it was before its last move.
 */
public final class SplashArea {
	/** By how much vanilla enlarges the box of whoever a bottle could hit. */
	private static final double HIT_MARGIN = 0.3F;
	private static final float MOST_MARGIN = 0.3F;
	private static final int TICKS_WITHOUT_MARGIN = 2;
	private static final float TICKS_PER_MARGIN = 20.0F;

	private SplashArea() {
	}

	/** The box of {@code potion} where it breaks. */
	public static AxisAlignedBB box(final EntityPotion potion, final MovingObjectPosition hit) {
		Vec3 start = potion.getPositionVector();
		Vec3 place = hit.hitVec;
		if (hit.entityHit != null) {
			// Vanilla only says where the feet of whoever was hit are.
			MovingObjectPosition surface = hit.entityHit.getEntityBoundingBox().expand(HIT_MARGIN, HIT_MARGIN, HIT_MARGIN)
					.calculateIntercept(start, start.addVector(potion.motionX, potion.motionY, potion.motionZ));
			place = surface == null ? start : surface.hitVec;
		}
		return potion.getEntityBoundingBox().offset(place.xCoord - start.xCoord, place.yCoord - start.yCoord, place.zCoord - start.zCoord);
	}

	/** The square of how far {@code target} is from the {@code box} of {@code potion}. */
	public static double distanceSquared(final EntityPotion potion, final AxisAlignedBB box, final EntityLivingBase target) {
		if (!target.isEntityAlive() || target instanceof EntityArmorStand) {
			return Double.POSITIVE_INFINITY;
		}
		double margin = margin(potion);
		AxisAlignedBB reach = target.getEntityBoundingBox().expand(margin, margin, margin);
		double x = gap(box.minX, box.maxX, reach.minX, reach.maxX);
		double y = gap(box.minY, box.maxY, reach.minY, reach.maxY);
		double z = gap(box.minZ, box.maxZ, reach.minZ, reach.maxZ);
		return x * x + y * y + z * z;
	}

	/** By how much 26.4.1 enlarges those that {@code projectile} could hit, more with every tick of its flight. */
	private static float margin(final Entity projectile) {
		return MathHelper.clamp_float((projectile.ticksExisted - TICKS_WITHOUT_MARGIN) / TICKS_PER_MARGIN, 0.0F, MOST_MARGIN);
	}

	private static double gap(final double min, final double max, final double otherMin, final double otherMax) {
		return Math.max(0.0, Math.max(otherMin - max, min - otherMax));
	}
}
