package com.urntt.version.mixin.client.effect;

import com.urntt.version.client.effect.Outlines;
import net.minecraft.client.renderer.entity.RenderLiving;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Outlines} leave out the leash of a mob. */
@Mixin(RenderLiving.class)
public abstract class GlowingLeashMixin {
	@Inject(method = "renderLeash", at = @At("HEAD"), cancellable = true)
	private void version$leaveOut(final CallbackInfo ci) {
		if (Outlines.areDrawing()) {
			ci.cancel();
		}
	}
}
