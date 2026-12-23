package com.urntt.version.mixin.client.tick;

import com.urntt.version.tick.Ticks;
import net.minecraft.client.particle.EffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Between two ticks of a frozen world, particles stay where they are instead of moving on from the last tick again and again. */
@Mixin(EffectRenderer.class)
public abstract class DrawnParticlesMixin {
	@ModifyArg(method = {"renderParticles", "renderLitParticles"}, index = 2, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/particle/EntityFX;renderParticle(Lnet/minecraft/client/renderer/WorldRenderer;Lnet/minecraft/entity/Entity;FFFFFF)V"))
	private float version$stay(final float partialTicks) {
		return Ticks.client().runs() ? partialTicks : 1.0F;
	}
}
