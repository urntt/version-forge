package com.urntt.version.gametest.mixin;

import com.urntt.version.client.entity.RemoteMovement;
import com.urntt.version.gametest.ToldMovements;
import com.urntt.version.network.MovePayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records what the client is told about how entities move, see {@link ToldMovements}. */
@Mixin(value = RemoteMovement.class, remap = false)
public abstract class RemoteMovementMixin {
	@Inject(method = "onTold", at = @At("HEAD"))
	private static void version$record(final MovePayload move, final CallbackInfo info) {
		ToldMovements.record(move);
	}
}
