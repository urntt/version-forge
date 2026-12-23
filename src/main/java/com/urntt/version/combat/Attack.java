package com.urntt.version.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;

/**
 * What a player's hit is, which decides how 26.4.1 makes it sound ({@code Player.attack}): several of these at once, as
 * bits. A sprinting hit of full strength sounds like one in addition to what else it is.
 */
public final class Attack {
	/** The player sprints, so the target is knocked back further. */
	public static final int KNOCKBACK = 1;
	/** The player falls, so the target takes more damage. */
	public static final int CRITICAL = 1 << 1;
	/** A sword's hit that also reaches those next to the target. */
	public static final int SWEEP = 1 << 2;
	/** A hit of full strength that is neither critical nor sweeping. */
	public static final int STRONG = 1 << 3;
	/** The target took no damage, for example because it was hurt just before. */
	public static final int NO_DAMAGE = 1 << 4;
	/** A hit before the attack had charged, see {@link Features#ATTACK_COOLDOWN}. */
	public static final int WEAK = 1 << 5;
	/** All bits that mean something. */
	public static final int ALL = KNOCKBACK | CRITICAL | SWEEP | STRONG | NO_DAMAGE | WEAK;

	private Attack() {
	}

	/**
	 * Whether {@link Features#ATTACK_COOLDOWN} and {@link Features#CRITS} let a falling hit by {@code player} be critical
	 * at all.
	 */
	public static boolean mayBeCritical(final EntityPlayer player, final float strength) {
		return AttackStrength.isFull(strength)
				&& !(player.isSprinting() && VersionRules.version(Features.CRITS, player) == GameVersion.V26_4_1);
	}

	/** Whether a hit by {@code player} is critical, as {@code EntityPlayer.attackTargetEntityWithCurrentItem} decides. */
	public static boolean isCritical(final EntityPlayer player, final Entity target, final float strength) {
		return player.fallDistance > 0.0F && !player.onGround && !player.isOnLadder() && !player.isInWater()
				&& !player.isPotionActive(Potion.blindness) && player.ridingEntity == null && target instanceof EntityLivingBase
				&& mayBeCritical(player, strength);
	}

	/**
	 * What a hit is that has just happened.
	 *
	 * @param sprinting whether the player sprinted when they hit
	 * @param critical whether the hit was critical
	 * @param sweeping whether it reached those next to the target
	 * @param hurt whether the target took damage
	 * @param full whether the attack had its full strength
	 */
	public static int of(final boolean sprinting, final boolean critical, final boolean sweeping, final boolean hurt,
			final boolean full) {
		int attack = sprinting && full ? KNOCKBACK : 0;
		if (!hurt) {
			return attack | NO_DAMAGE;
		}
		if (critical) {
			attack |= CRITICAL;
		}
		if (sweeping) {
			attack |= SWEEP;
		}
		return critical || sweeping ? attack : attack | (full ? STRONG : WEAK);
	}
}
