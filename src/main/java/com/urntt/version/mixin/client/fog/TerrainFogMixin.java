package com.urntt.version.mixin.client.fog;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.fog.TerrainFog;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.util.EnumWorldBlockLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the blocks with {@link TerrainFog}. */
@Mixin(RenderGlobal.class)
public abstract class TerrainFogMixin {
	private static final String RENDER_LAYER = "renderBlockLayer(Lnet/minecraft/util/EnumWorldBlockLayer;)V";

	@Inject(method = RENDER_LAYER, at = @At("HEAD"))
	private void version$startFog(final EnumWorldBlockLayer layer, final CallbackInfo info) {
		ClientProxy.worldFog().terrain().begin();
	}

	@Inject(method = RENDER_LAYER, at = @At("RETURN"))
	private void version$endFog(final EnumWorldBlockLayer layer, final CallbackInfo info) {
		ClientProxy.worldFog().terrain().finish();
	}
}
