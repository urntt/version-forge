package com.urntt.version.mixin.combat;

import com.google.common.collect.Multimap;
import com.urntt.version.VersionRules;
import com.urntt.version.combat.DamageRules;
import com.urntt.version.combat.Knockback;
import com.urntt.version.combat.WeaponDamage;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * What happens to those who are hurt: {@link Features#KNOCKBACK}, {@link Features#ARMOR} of mobs, and {@link
 * Features#FALL_DAMAGE}. Also {@link Features#WEAPONS} of everyone who takes one in hand.
 */
@Mixin(EntityLivingBase.class)
public abstract class LivingDamageMixin {
	/** 26.4.1 adds this to a fall before it rounds the damage down. */
	@Unique
	private static final double version$FALL_TOLERANCE = 1.0E-6;

	@Shadow
	protected abstract void damageArmor(float damage);

	@Inject(method = "knockBack", at = @At("HEAD"), cancellable = true)
	private void version$knockBack(final Entity attacker, final float damage, final double x, final double z,
			final CallbackInfo info) {
		if (Knockback.isNewer()) {
			Knockback.push((EntityLivingBase) (Object) this, Knockback.HIT, x, z);
			info.cancel();
		}
	}

	/** Forge calculates the armor of players elsewhere, see {@link PlayerRulesMixin}. */
	@Inject(method = "applyArmorCalculations", at = @At("HEAD"), cancellable = true)
	private void version$applyArmor(final DamageSource source, final float damage, final CallbackInfoReturnable<Float> info) {
		if (!source.isUnblockable() && VersionRules.server(Features.ARMOR) == GameVersion.V26_4_1) {
			this.damageArmor(damage);
			info.setReturnValue(DamageRules.afterArmor((EntityLivingBase) (Object) this, damage));
		}
	}

	/**
	 * Vanilla leaves the movement that ends a fall out of it. It checks for water after this, which still takes away the
	 * whole fall.
	 */
	@Inject(method = "updateFallState", at = @At("HEAD"))
	private void version$countLanding(final double y, final boolean onGround, final Block block, final BlockPos pos,
			final CallbackInfo info) {
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		if (onGround && y < 0.0 && !self.isInWater() && VersionRules.version(Features.FALL_DAMAGE, self) == GameVersion.V26_4_1) {
			self.fallDistance -= (float) y;
		}
	}

	@Redirect(method = "fall", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/MathHelper;ceiling_float_int(F)I"))
	private int version$roundFallDamage(final float damage) {
		return VersionRules.version(Features.FALL_DAMAGE, (EntityLivingBase) (Object) this) == GameVersion.V26_4_1
				? MathHelper.floor_double(damage + version$FALL_TOLERANCE) : MathHelper.ceiling_float_int(damage);
	}

	/**
	 * Vanilla takes away the attributes of the last item, which it knows by their ids, and adds those of the new one. It
	 * also does so around saving an entity.
	 */
	@Redirect(method = {"onUpdate", "writeEntityToNBT"},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;getAttributeModifiers()Lcom/google/common/collect/Multimap;"))
	private Multimap<String, AttributeModifier> version$weaponDamage(final ItemStack stack) {
		return VersionRules.server(Features.WEAPONS) == GameVersion.V26_4_1 ? WeaponDamage.newerAttributes(stack)
				: stack.getAttributeModifiers();
	}
}
