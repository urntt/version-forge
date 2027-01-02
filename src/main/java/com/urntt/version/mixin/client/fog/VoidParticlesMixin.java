package com.urntt.version.mixin.client.fog;

import com.urntt.version.client.fog.VoidFog;
import net.minecraft.client.multiplayer.WorldClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The particles of {@link VoidFog}. Vanilla's method still has the name of theirs. */
@Mixin(WorldClient.class)
public abstract class VoidParticlesMixin {
	@Inject(method = "doVoidFogParticles", at = @At("RETURN"))
	private void version$addParticles(final int x, final int y, final int z, final CallbackInfo info) {
		WorldClient world = (WorldClient) (Object) this;
		VoidFog.addParticles(world, world.rand);
	}
}
