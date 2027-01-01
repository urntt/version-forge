package com.urntt.version.mixin.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.combat.Attack;
import com.urntt.version.combat.AttackStrength;
import com.urntt.version.combat.KeptSpeed;
import com.urntt.version.combat.Knockback;
import com.urntt.version.combat.SweepAttack;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.AttackPayload;
import com.urntt.version.network.HeartsPayload;
import com.urntt.version.network.VersionNetworking;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A player's hit, on both sides: {@link Features#ATTACK_COOLDOWN}, {@link Features#CRITS}, {@link Features#KNOCKBACK},
 * {@link Features#ATTACK_EXHAUSTION}, and {@link Features#SWEEP}. The server also tells the clients with the mod what the
 * hit was, for {@link Features#ATTACK_SOUNDS} and the sweep's particle.
 */
@Mixin(EntityPlayer.class)
public abstract class PlayerAttackMixin {
	private static final String HURT = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z";
	/** Only called once the target took damage, and before anything else about the target changes. */
	private static final String AFTER_HURT = "Lnet/minecraft/entity/player/EntityPlayer;setLastAttacker(Lnet/minecraft/entity/Entity;)V";
	@Unique
	private static final float version$NEWER_EXHAUSTION = 0.1F;
	/** Harder hits make hearts jump out of the target, see {@link Features#DAMAGE_HEARTS}. */
	@Unique
	private static final float version$LEAST_DAMAGE_SHOWN = 2.0F;

	/** What the player's hit is, from before it hurts the target until the end of the attack; otherwise 0. */
	@Unique
	private int version$attack;
	/** The damage of the player and their weapon in the last attack, without enchantments. */
	@Unique
	private float version$damage;

	/** The health of the target before the last attack. */
	@Unique
	private float version$health;

	/** Vanilla asks once, for the damage of the player and their weapon, after it knows that there is an attack. */
	@Redirect(method = "attackTargetEntityWithCurrentItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/ai/attributes/IAttributeInstance;getAttributeValue()D"))
	private double version$weakenDamage(final IAttributeInstance damage) {
		EntityPlayer player = (EntityPlayer) (Object) this;
		double weakened = damage.getAttributeValue() * AttackStrength.damageScale(AttackStrength.of(player).attack(player));
		this.version$damage = (float) weakened;
		return weakened;
	}

	@Redirect(method = "attackTargetEntityWithCurrentItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/enchantment/EnchantmentHelper;getModifierForCreature(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/EnumCreatureAttribute;)F"))
	private float version$weakenEnchantments(final ItemStack weapon, final EnumCreatureAttribute target) {
		return EnchantmentHelper.getModifierForCreature(weapon, target) * this.version$strength();
	}

	@Redirect(method = "attackTargetEntityWithCurrentItem",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;isSprinting()Z"))
	private boolean version$pushesBySprinting(final EntityPlayer player) {
		return player.isSprinting() && (AttackStrength.isFull(this.version$strength())
				|| VersionRules.version(Features.KNOCKBACK, player) != GameVersion.V26_4_1);
	}

	/** One of the conditions a critical hit has to meet. */
	@Redirect(method = "attackTargetEntityWithCurrentItem",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;isInWater()Z"))
	private boolean version$ruleOutCrits(final EntityPlayer player) {
		return player.isInWater() || !Attack.mayBeCritical(player, this.version$strength());
	}

	@Inject(method = "attackTargetEntityWithCurrentItem", at = @At(value = "INVOKE", target = HURT))
	private void version$beforeHurt(final Entity target, final CallbackInfo ci) {
		EntityPlayer player = (EntityPlayer) (Object) this;
		if (player instanceof EntityPlayerMP) {
			float strength = this.version$strength();
			this.version$attack = Attack.of(player.isSprinting(), Attack.isCritical(player, target, strength),
					SweepAttack.applies((EntityPlayerMP) player, strength), true, AttackStrength.isFull(strength));
			this.version$health = target instanceof EntityLivingBase ? ((EntityLivingBase) target).getHealth() : 0.0F;
		}
	}

	@Redirect(method = "attackTargetEntityWithCurrentItem",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;addVelocity(DDD)V"))
	private void version$pushFurther(final Entity target, final double x, final double y, final double z) {
		EntityPlayer player = (EntityPlayer) (Object) this;
		if (target instanceof EntityLivingBase && player instanceof EntityPlayerMP && Knockback.isNewer()) {
			int levels = EnchantmentHelper.getKnockbackModifier(player) + (this.version$pushesBySprinting(player) ? 1 : 0);
			float yaw = player.rotationYaw * (float) Math.PI / 180.0F;
			Knockback.push((EntityLivingBase) target, levels * Knockback.LEVEL, MathHelper.sin(yaw), -MathHelper.cos(yaw));
		} else {
			target.addVelocity(x, y, z);
		}
	}

	/** Vanilla asks a hit player whether to tell them of their speed now and to restore the one from before. */
	@Redirect(method = "attackTargetEntityWithCurrentItem",
			at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;velocityChanged:Z", opcode = Opcodes.GETFIELD))
	private boolean version$tellSpeedNow(final Entity target) {
		return target.velocityChanged && !KeptSpeed.keep((EntityPlayer) (Object) this, (EntityPlayerMP) target);
	}

	@Inject(method = "attackTargetEntityWithCurrentItem", at = @At(value = "INVOKE", target = AFTER_HURT))
	private void version$afterHurt(final Entity target, final CallbackInfo ci) {
		if (this.version$attack == 0) {
			return;
		}
		EntityPlayer player = (EntityPlayer) (Object) this;
		int attack = this.version$attack;
		this.version$attack = 0;
		if ((attack & Attack.SWEEP) != 0) {
			SweepAttack.sweep(player, target, this.version$strength(), this.version$damage);
		}
		VersionNetworking.sendAttack((EntityPlayerMP) player, new AttackPayload(attack, player));
		if (target instanceof EntityLivingBase) {
			float damage = this.version$health - ((EntityLivingBase) target).getHealth();
			if (damage > version$LEAST_DAMAGE_SHOWN) {
				VersionNetworking.sendHearts((EntityPlayerMP) player, new HeartsPayload(target.posX, target.posY + target.height / 2.0F,
						target.posZ, (int) (damage / 2.0F)));
			}
		}
	}

	@ModifyArg(method = "attackTargetEntityWithCurrentItem",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;addExhaustion(F)V"))
	private float version$exhaustion(final float vanilla) {
		return VersionRules.version(Features.ATTACK_EXHAUSTION, (EntityPlayer) (Object) this) == GameVersion.V26_4_1
				? version$NEWER_EXHAUSTION : vanilla;
	}

	@Inject(method = "attackTargetEntityWithCurrentItem", at = @At("RETURN"))
	private void version$noDamage(final Entity target, final CallbackInfo ci) {
		if (this.version$attack != 0) {
			int attack = this.version$attack & Attack.KNOCKBACK | Attack.NO_DAMAGE;
			this.version$attack = 0;
			EntityPlayerMP player = (EntityPlayerMP) (Object) this;
			VersionNetworking.sendAttack(player, new AttackPayload(attack, player));
		}
	}

	/** The strength of the attack that is happening. */
	@Unique
	private float version$strength() {
		return AttackStrength.of((EntityPlayer) (Object) this).lastAttack();
	}
}
