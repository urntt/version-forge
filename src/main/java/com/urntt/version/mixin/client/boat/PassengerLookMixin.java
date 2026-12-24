package com.urntt.version.mixin.client.boat;

import com.urntt.version.boat.Boats;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The mouse turns the passengers of {@link Boats} only as far as they can turn their heads. */
@Mixin(Entity.class)
public abstract class PassengerLookMixin {
	@Inject(method = "setAngles", at = @At("RETURN"))
	private void version$limit(final float yaw, final float pitch, final CallbackInfo ci) {
		Boats.onTurned((Entity) (Object) this);
	}
}
