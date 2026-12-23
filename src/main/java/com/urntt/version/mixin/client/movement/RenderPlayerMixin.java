package com.urntt.version.mixin.client.movement;

import com.urntt.version.client.movement.RenderedPlayer;
import com.urntt.version.client.movement.SwimmingModel;
import com.urntt.version.feature.Features;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws players in the poses of {@link Features#SNEAK_BOX} and {@link Features#POSES}. */
@Mixin(RenderPlayer.class)
public abstract class RenderPlayerMixin {
	private static final String DO_RENDER = "doRender(Lnet/minecraft/client/entity/AbstractClientPlayer;DDDFF)V";

	@Inject(method = DO_RENDER, at = @At("HEAD"))
	private void version$start(final AbstractClientPlayer player, final double x, final double y, final double z, final float yaw,
			final float partialTicks, final CallbackInfo ci) {
		RenderedPlayer.start(player);
	}

	@Inject(method = DO_RENDER, at = @At("RETURN"))
	private void version$end(final AbstractClientPlayer player, final double x, final double y, final double z, final float yaw,
			final float partialTicks, final CallbackInfo ci) {
		RenderedPlayer.end();
	}

	@Inject(method = "rotateCorpse(Lnet/minecraft/client/entity/AbstractClientPlayer;FFF)V", at = @At("RETURN"))
	private void version$layDown(final AbstractClientPlayer player, final float age, final float yaw, final float partialTicks,
			final CallbackInfo ci) {
		if (!player.isPlayerSleeping()) {
			SwimmingModel.lay(player, partialTicks);
		}
	}
}
