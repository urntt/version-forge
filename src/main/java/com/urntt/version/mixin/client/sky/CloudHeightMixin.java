package com.urntt.version.mixin.client.sky;

import com.urntt.version.client.sky.CloudHeight;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.world.WorldProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Draws the clouds at {@link CloudHeight}. */
@Mixin(RenderGlobal.class)
public abstract class CloudHeightMixin {
	private static final String HEIGHT = "Lnet/minecraft/world/WorldProvider;getCloudHeight()F";

	@Redirect(method = "renderClouds(FI)V", at = @At(value = "INVOKE", target = HEIGHT))
	private float version$fastHeight(final WorldProvider provider) {
		return CloudHeight.of(provider.getCloudHeight());
	}

	@Redirect(method = "renderCloudsFancy(FI)V", at = @At(value = "INVOKE", target = HEIGHT))
	private float version$fancyHeight(final WorldProvider provider) {
		return CloudHeight.of(provider.getCloudHeight());
	}
}
