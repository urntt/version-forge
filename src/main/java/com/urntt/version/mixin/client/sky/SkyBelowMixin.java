package com.urntt.version.mixin.client.sky;

import com.urntt.version.VersionRules;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.sky.SkyBelow;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#SKY_BELOW}, see {@link SkyBelow}. */
@Mixin(RenderGlobal.class)
public abstract class SkyBelowMixin {
	@Shadow
	@Final
	private Minecraft mc;

	/** After the stars, where vanilla starts with what is below the horizon, which ends the sky of the overworld. */
	@Inject(method = "renderSky(FI)V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/entity/EntityPlayerSP;getPositionEyes(F)Lnet/minecraft/util/Vec3;"), cancellable = true)
	private void version$coverBelow(final float partialTicks, final int pass, final CallbackInfo info) {
		if (VersionRules.client(Features.SKY_BELOW) != GameVersion.V26_4_1) {
			return;
		}
		Entity viewer = this.mc.getRenderViewEntity();
		SkyBelow.draw(viewer, this.mc.thePlayer.getPositionEyes(partialTicks).yCoord, ClientProxy.worldFog().color(), partialTicks);
		GlStateManager.depthMask(true);
		info.cancel();
	}
}
