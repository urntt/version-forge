package com.urntt.version.mixin.tick;

import com.urntt.version.tick.Ticks;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Players do not push anything in a frozen world of the server, or it would fly off later ({@code ServerPlayer.pushEntities}). */
@Mixin(EntityLivingBase.class)
public abstract class FrozenPushMixin {
	@Inject(method = "collideWithNearbyEntities", cancellable = true, at = @At("HEAD"))
	private void version$pushNothing(final CallbackInfo info) {
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		if (!self.worldObj.isRemote && Ticks.isFrozen(self.worldObj)) {
			info.cancel();
		}
	}
}
