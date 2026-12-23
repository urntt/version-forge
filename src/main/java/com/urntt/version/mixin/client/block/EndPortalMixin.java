package com.urntt.version.mixin.client.block;

import com.urntt.version.VersionRules;
import com.urntt.version.client.block.EndPortalSurface;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.renderer.tileentity.TileEntityEndPortalRenderer;
import net.minecraft.tileentity.TileEntityEndPortal;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#END_PORTAL}. */
@Mixin(TileEntityEndPortalRenderer.class)
public abstract class EndPortalMixin {
	@Shadow
	@Final
	private static ResourceLocation END_SKY_TEXTURE;
	@Shadow
	@Final
	private static ResourceLocation END_PORTAL_TEXTURE;

	@Inject(method = "renderTileEntityAt(Lnet/minecraft/tileentity/TileEntityEndPortal;DDDFI)V", at = @At("HEAD"), cancellable = true)
	private void version$drawSurface(final TileEntityEndPortal portal, final double x, final double y, final double z, final float partialTicks,
			final int destroyStage, final CallbackInfo info) {
		if (VersionRules.client(Features.END_PORTAL) == GameVersion.V26_4_1) {
			EndPortalSurface.draw(portal.getWorld(), END_SKY_TEXTURE, END_PORTAL_TEXTURE, x, y, z, partialTicks);
			info.cancel();
		}
	}
}
