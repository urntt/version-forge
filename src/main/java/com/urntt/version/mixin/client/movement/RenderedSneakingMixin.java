package com.urntt.version.mixin.client.movement;

import com.urntt.version.client.movement.RenderedPlayer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets other players look like their pose, see {@link RenderedPlayer}. The local player has its own answer. */
@Mixin(Entity.class)
public abstract class RenderedSneakingMixin {
	@Inject(method = "isSneaking", at = @At("RETURN"), cancellable = true)
	private void version$lookSneaking(final CallbackInfoReturnable<Boolean> cir) {
		cir.setReturnValue(RenderedPlayer.looksSneaking((Entity) (Object) this, cir.getReturnValueZ()));
	}
}
