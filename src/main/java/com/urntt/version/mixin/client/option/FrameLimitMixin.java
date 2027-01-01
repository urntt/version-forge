package com.urntt.version.mixin.client.option;

import com.urntt.version.client.ClientProxy;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies {@link com.urntt.version.client.option.NewerOption#REDUCED_FRAMES}. */
@Mixin(Minecraft.class)
public abstract class FrameLimitMixin {
	@Inject(method = "getLimitFramerate", at = @At("RETURN"), cancellable = true)
	private void version$reduceFrames(final CallbackInfoReturnable<Integer> cir) {
		int limit = ClientProxy.reducedFrames().limit(cir.getReturnValueI());
		if (limit != cir.getReturnValueI()) {
			cir.setReturnValue(limit);
		}
	}
}
