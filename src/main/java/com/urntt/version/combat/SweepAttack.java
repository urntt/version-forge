package com.urntt.version.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.enchantment.SweepingEdge;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.combat.PlayerConnectionAccessor;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;

/**
 * {@link Features#SWEEP}: in 26.4.1, a sword's hit on the ground also hurts those next to the target ({@code
 * Player.isSweepAttack}, {@code Player.doSweepAttack}).
 */
public final class SweepAttack {
	/** What those next to the target take, before the sword's enchantments. */
	private static final float DAMAGE = 1.0F;
	private static final float KNOCKBACK = 0.4F;
	/** How far beside the target's box others are reached, and how far above and below it. */
	private static final double REACH = 1.0;
	private static final double HEIGHT = 0.25;
	private static final double MAX_DISTANCE_SQUARED = 9.0;
	/** A player who was faster than this many times their walking speed attribute in the last tick does not sweep. */
	private static final double MAX_SPEED = 2.5;
	/** For how many seconds each level of Fire Aspect sets on fire. */
	private static final int FIRE_SECONDS = 4;

	private SweepAttack() {
	}

	/**
	 * Whether a hit by {@code player} that hurts its target sweeps. The server asks right before the hit. A critical hit
	 * never does, because it happens in the air.
	 */
	public static boolean applies(final EntityPlayerMP player, final float strength) {
		if (!AttackStrength.isFull(strength) || VersionRules.server(Features.SWEEP) != GameVersion.V26_4_1 || player.isSprinting() || !player.onGround) {
			return false;
		}
		if (player.playerNetServerHandler == null) {
			// A mod's fake player, which does not move by itself.
			return isSword(player.getHeldItem());
		}
		PlayerConnectionAccessor connection = (PlayerConnectionAccessor) player.playerNetServerHandler;
		double x = player.posX - connection.version$lastX();
		double z = player.posZ - connection.version$lastZ();
		double maxSpeed = player.getAIMoveSpeed() * MAX_SPEED;
		return x * x + z * z < maxSpeed * maxSpeed && isSword(player.getHeldItem());
	}

	private static boolean isSword(final ItemStack stack) {
		return stack != null && stack.getItem() instanceof ItemSword;
	}

	/**
	 * Hurts those next to {@code target}, which {@code player} has just hurt with {@code strength}.
	 *
	 * @param targetDamage what the target took without the sword's enchantments, of which {@link Features#SWEEPING_EDGE}
	 *                     passes on a part
	 */
	public static void sweep(final EntityPlayer player, final Entity target, final float strength, final float targetDamage) {
		ItemStack sword = player.getHeldItem();
		double sin = MathHelper.sin(player.rotationYaw * (float) Math.PI / 180.0F);
		double cos = MathHelper.cos(player.rotationYaw * (float) Math.PI / 180.0F);
		float base = DAMAGE + SweepingEdge.ratio(sword, player.worldObj) * targetDamage;
		int fireAspect = EnchantmentHelper.getFireAspectModifier(player);
		for (EntityLivingBase nearby : player.worldObj.getEntitiesWithinAABB(EntityLivingBase.class,
				target.getEntityBoundingBox().expand(REACH, HEIGHT, REACH))) {
			if (nearby == player || nearby == target || player.isOnSameTeam(nearby)
					|| nearby instanceof EntityArmorStand && ((EntityArmorStand) nearby).hasMarker()
					|| player.getDistanceSqToEntity(nearby) >= MAX_DISTANCE_SQUARED) {
				continue;
			}
			float damage = (base + EnchantmentHelper.getModifierForCreature(sword, nearby.getCreatureAttribute())) * strength;
			if (nearby.attackEntityFrom(DamageSource.causePlayerDamage(player), damage)) {
				nearby.knockBack(player, KNOCKBACK, sin, -cos);
				EnchantmentHelper.applyThornEnchantments(nearby, player);
				EnchantmentHelper.applyArthropodEnchantments(player, nearby);
				if (fireAspect > 0) {
					nearby.setFire(fireAspect * FIRE_SECONDS);
				}
			}
		}
	}
}
