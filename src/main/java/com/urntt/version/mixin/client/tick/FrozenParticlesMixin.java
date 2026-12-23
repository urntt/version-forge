package com.urntt.version.mixin.client.tick;

import com.urntt.version.tick.Ticks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.particle.EffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** No particles move or appear by themselves in a frozen world. */
@Mixin(Minecraft.class)
public abstract class FrozenParticlesMixin {
	@Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/EffectRenderer;updateEffects()V"))
	private void version$moveParticles(final EffectRenderer particles) {
		if (Ticks.client().runs()) {
			particles.updateEffects();
		}
	}

	@Redirect(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/WorldClient;doVoidFogParticles(III)V"))
	private void version$addParticles(final WorldClient world, final int x, final int y, final int z) {
		if (Ticks.client().runs()) {
			world.doVoidFogParticles(x, y, z);
		}
	}
}
