package com.urntt.version.mixin.projectile;

import com.urntt.version.feature.Features;
import com.urntt.version.projectile.ShooterMotion;
import com.urntt.version.projectile.Spread;
import java.util.Random;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#SHOOTER_MOTION} and {@link Features#PROJECTILE_SPREAD} of snowballs, eggs, ender pearls, potions, and
 * bottles o' enchanting.
 */
@Mixin(EntityThrowable.class)
public abstract class ThrownMixin {
	@Inject(method = "<init>(Lnet/minecraft/world/World;Lnet/minecraft/entity/EntityLivingBase;)V", at = @At("RETURN"))
	private void version$addThrowerMotion(final World world, final EntityLivingBase thrower, final CallbackInfo info) {
		ShooterMotion.addTo((EntityThrowable) (Object) this, thrower);
	}

	@Redirect(method = "setThrowableHeading", at = @At(value = "INVOKE", target = "Ljava/util/Random;nextGaussian()D", remap = false))
	private double version$deviate(final Random random) {
		return Spread.next((EntityThrowable) (Object) this, random);
	}
}
