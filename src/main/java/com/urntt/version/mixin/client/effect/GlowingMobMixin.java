package com.urntt.version.mixin.client.effect;

import com.urntt.version.client.effect.Outlines;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The shape of a mob or player for {@link Outlines}. */
@Mixin(RendererLivingEntity.class)
public abstract class GlowingMobMixin {
	/** Glowing gives away who is invisible. */
	@Redirect(method = "renderModel", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;isInvisible()Z"))
	private boolean version$showInvisible(final EntityLivingBase entity) {
		return entity.isInvisible() && !Outlines.areDrawing();
	}

	@Inject(method = "renderName", at = @At("HEAD"), cancellable = true)
	private void version$leaveOutName(final CallbackInfo ci) {
		if (Outlines.areDrawing()) {
			ci.cancel();
		}
	}
}
