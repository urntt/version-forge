package com.urntt.version.mixin.client.fog;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.fog.WorldFog;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.tileentity.TileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The same as {@link FarEntityFogMixin} for chests and other blocks that are not drawn with the rest, see {@link WorldFog#startFar}. */
@Mixin(TileEntityRendererDispatcher.class)
public abstract class FarBlockEntityFogMixin {
	private static final String RENDER = "renderTileEntityAt(Lnet/minecraft/tileentity/TileEntity;DDDFI)V";

	@Inject(method = RENDER, at = @At("HEAD"))
	private void version$startFog(final TileEntity entity, final double x, final double y, final double z, final float partialTicks,
			final int damage, final CallbackInfo info) {
		ClientProxy.worldFog().startFar(x, y, z);
	}

	@Inject(method = RENDER, at = @At("RETURN"))
	private void version$endFog(final TileEntity entity, final double x, final double y, final double z, final float partialTicks,
			final int damage, final CallbackInfo info) {
		ClientProxy.worldFog().endFar(x, y, z);
	}
}
