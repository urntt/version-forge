package com.urntt.version.mixin.combat;

import com.urntt.version.combat.Knockback;
import com.urntt.version.feature.Features;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.util.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The further push of a mob's weapon with the Knockback enchantment, for {@link Features#KNOCKBACK}. */
@Mixin(EntityMob.class)
public abstract class MobAttackMixin {
	@Redirect(method = "attackEntityAsMob",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;addVelocity(DDD)V"))
	private void version$pushFurther(final Entity target, final double x, final double y, final double z) {
		EntityMob mob = (EntityMob) (Object) this;
		if (target instanceof EntityLivingBase && Knockback.isNewer()) {
			float yaw = mob.rotationYaw * (float) Math.PI / 180.0F;
			Knockback.push((EntityLivingBase) target, EnchantmentHelper.getKnockbackModifier(mob) * Knockback.LEVEL,
					MathHelper.sin(yaw), -MathHelper.cos(yaw));
		} else {
			target.addVelocity(x, y, z);
		}
	}
}
