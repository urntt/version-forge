package com.urntt.version.mixin.client.movement;

import com.urntt.version.client.LocalPlayerPusher;
import com.urntt.version.feature.Features;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#ENTITY_PUSH}, for other players, whose update leaves out that of other living entities. */
@Mixin(EntityOtherPlayerMP.class)
public abstract class OtherPlayerPushMixin {
	@Inject(method = "onLivingUpdate", at = @At("RETURN"))
	private void version$pushAfterUpdate(final CallbackInfo ci) {
		((LocalPlayerPusher) (Object) this).version$pushLocalPlayer();
	}
}
