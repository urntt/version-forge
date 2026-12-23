package com.urntt.version.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;

/** {@link Features#KNOCKBACK} as in 26.4.1 ({@code LivingEntity.knockback}). */
public final class Knockback {
	/** How strongly any hit pushes, in both versions. */
	public static final double HIT = 0.4F;
	/** What sprinting and each level of the Knockback enchantment add. */
	public static final double LEVEL = 0.5;
	private static final double MAX_LIFT = 0.4;
	/** Below this squared length, the direction is picked at random. */
	private static final double LEAST_DIRECTION = 1.0E-5F;
	private static final double RANDOM_DIRECTION = 0.01;

	private Knockback() {
	}

	/** Whether those who are hit on the server are pushed as in 26.4.1. */
	public static boolean isNewer() {
		return VersionRules.server(Features.KNOCKBACK) == GameVersion.V26_4_1;
	}

	/**
	 * Pushes {@code target} away from where {@code x} and {@code z} point. Resistance makes the push weaker instead of
	 * leaving it to chance, and it only lifts those who stand on the ground.
	 */
	public static void push(final EntityLivingBase target, final double power, final double x, final double z) {
		double left = power * (1.0 - target.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue());
		if (left <= 0.0) {
			return;
		}
		double awayX = x;
		double awayZ = z;
		while (awayX * awayX + awayZ * awayZ < LEAST_DIRECTION) {
			awayX = (target.getRNG().nextDouble() - target.getRNG().nextDouble()) * RANDOM_DIRECTION;
			awayZ = (target.getRNG().nextDouble() - target.getRNG().nextDouble()) * RANDOM_DIRECTION;
		}
		double length = Math.sqrt(awayX * awayX + awayZ * awayZ);
		target.motionX = target.motionX / 2.0 - awayX / length * left;
		target.motionZ = target.motionZ / 2.0 - awayZ / length * left;
		if (target.onGround) {
			target.motionY = Math.min(MAX_LIFT, target.motionY / 2.0 + left);
		}
		target.isAirBorne = true;
		// Vanilla tells players of the push only if their resistance did not happen to prevent it.
		target.velocityChanged = true;
	}
}
