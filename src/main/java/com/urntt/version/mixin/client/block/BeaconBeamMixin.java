package com.urntt.version.mixin.client.block;

import com.urntt.version.VersionRules;
import com.urntt.version.client.block.BeaconBeam;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.renderer.tileentity.TileEntityBeaconRenderer;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#BEACON_BEAM}. */
@Mixin(TileEntityBeaconRenderer.class)
public abstract class BeaconBeamMixin extends TileEntitySpecialRenderer<TileEntityBeacon> {
	@Shadow
	@Final
	private static ResourceLocation beaconBeam;

	/** Only reached if there is a beam. */
	@Inject(method = "renderTileEntityAt(Lnet/minecraft/tileentity/TileEntityBeacon;DDDFI)V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/GlStateManager;disableFog()V"), cancellable = true)
	private void version$drawBeam(final TileEntityBeacon beacon, final double x, final double y, final double z, final float partialTicks,
			final int destroyStage, final CallbackInfo info) {
		if (VersionRules.client(Features.BEACON_BEAM) == GameVersion.V26_4_1) {
			this.bindTexture(beaconBeam);
			BeaconBeam.draw(beacon, x, y, z, partialTicks);
			info.cancel();
		}
	}
}
