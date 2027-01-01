package com.urntt.version.mixin.client.fog;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.fog.WorldFog;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Entities where the world ends are in its fog as the blocks around them, see {@link WorldFog#startFar}. */
@Mixin(RenderManager.class)
public abstract class FarEntityFogMixin {
	private static final String RENDER = "doRenderEntity(Lnet/minecraft/entity/Entity;DDDFFZ)Z";

	@Inject(method = RENDER, at = @At("HEAD"))
	private void version$startFog(final Entity entity, final double x, final double y, final double z, final float yaw, final float partialTicks,
			final boolean hidesBox, final CallbackInfoReturnable<Boolean> info) {
		ClientProxy.worldFog().startFar(x, y, z);
	}

	@Inject(method = RENDER, at = @At("RETURN"))
	private void version$endFog(final Entity entity, final double x, final double y, final double z, final float yaw, final float partialTicks,
			final boolean hidesBox, final CallbackInfoReturnable<Boolean> info) {
		ClientProxy.worldFog().endFar(x, y, z);
	}
}
