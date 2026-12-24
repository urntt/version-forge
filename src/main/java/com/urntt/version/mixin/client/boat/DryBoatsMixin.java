package com.urntt.version.mixin.client.boat;

import com.urntt.version.client.boat.BoatPictures;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps the water out of the boats of {@link BoatPictures}. */
@Mixin(RenderGlobal.class)
public abstract class DryBoatsMixin {
	@Inject(method = "renderEntities", at = @At("HEAD"))
	private void version$startFrame(final Entity viewer, final ICamera camera, final float partialTicks, final CallbackInfo ci) {
		BoatPictures.startFrame();
	}

	@Inject(method = "renderEntities", at = @At("RETURN"))
	private void version$keepWaterOut(final Entity viewer, final ICamera camera, final float partialTicks, final CallbackInfo ci) {
		BoatPictures.keepWaterOut();
	}
}
