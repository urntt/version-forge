package com.urntt.version.mixin.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.client.animation.NewerCape;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerCape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#CAPE}, see {@link NewerCape}. */
@Mixin(LayerCape.class)
public abstract class CapeMixin {
	@Shadow
	@Final
	private RenderPlayer playerRenderer;

	@Inject(method = "doRenderLayer(Lnet/minecraft/client/entity/AbstractClientPlayer;FFFFFFF)V", at = @At("HEAD"), cancellable = true)
	private void version$draw(final AbstractClientPlayer player, final float limbSwing, final float limbSwingAmount, final float partialTicks,
			final float age, final float headYaw, final float headPitch, final float scale, final CallbackInfo info) {
		if (VersionRules.client(Features.CAPE) == GameVersion.V26_4_1) {
			NewerCape.draw(this.playerRenderer, player, partialTicks);
			info.cancel();
		}
	}
}
