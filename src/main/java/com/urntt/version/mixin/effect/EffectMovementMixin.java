package com.urntt.version.mixin.effect;

import com.urntt.version.effect.NewerEffect;
import com.urntt.version.feature.Features;
import com.urntt.version.movement.FluidSinker;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#LEVITATION}: how Levitation and Slow Falling move a mob or player ({@code LivingEntity.travel}). */
@Mixin(EntityLivingBase.class)
public abstract class EffectMovementMixin {
	@ModifyConstant(method = "moveEntityWithHeading", constant = @Constant(doubleValue = 0.08))
	private double version$pullInAir(final double vanilla) {
		return NewerEffect.gravity((EntityLivingBase) (Object) this, vanilla);
	}

	@ModifyConstant(method = "moveEntityWithHeading", constant = @Constant(doubleValue = 0.02, ordinal = 0))
	private double version$pullInLava(final double vanilla) {
		return (this instanceof FluidSinker ? ((FluidSinker) this).version$sinkInLava(vanilla) : vanilla)
				* NewerEffect.fluidGravity((EntityLivingBase) (Object) this);
	}

	@ModifyConstant(method = "moveEntityWithHeading", constant = @Constant(doubleValue = 0.02, ordinal = 1))
	private double version$pullInWater(final double vanilla) {
		return (this instanceof FluidSinker ? ((FluidSinker) this).version$sinkInWater(vanilla) : vanilla)
				* NewerEffect.fluidGravity((EntityLivingBase) (Object) this);
	}

	@Inject(method = "updateFallState", at = @At("HEAD"))
	private void version$endFall(final CallbackInfo ci) {
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		if (NewerEffect.endsFall(self)) {
			self.fallDistance = 0.0F;
		}
	}
}
