package com.urntt.version.combat;

import com.urntt.version.feature.Features;
import java.util.OptionalDouble;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;

/**
 * Where a hit comes from as in 26.4.1 ({@code LivingEntity.dealDefaultKnockback}), for {@link Features#HURT_TILT}: from the
 * entity that touched the player, or for one that flies, from where it flies.
 */
public final class HurtDirection {
	private HurtDirection() {
	}

	/** The direction in degrees from where {@code target} looks, or empty for damage that comes from nowhere. */
	public static OptionalDouble of(final DamageSource source, final EntityLivingBase target) {
		Entity direct = source.getSourceOfDamage();
		if (direct == null || source.isExplosion()) {
			return OptionalDouble.empty();
		}
		boolean flies = (direct instanceof IProjectile || direct instanceof EntityFireball || direct instanceof EntityFishHook)
				&& !(direct instanceof EntityPotion);
		double x = flies ? -direct.motionX : direct.posX - target.posX;
		double z = flies ? -direct.motionZ : direct.posZ - target.posZ;
		return OptionalDouble.of((float) (MathHelper.atan2(z, x) * 180.0 / Math.PI - target.rotationYaw));
	}
}
