package com.urntt.version.mixin.boat;

import com.urntt.version.boat.Boats;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The world's part of {@link Boats}. */
@Mixin(World.class)
public abstract class CarriedEntitiesMixin {
	/**
	 * Vanilla makes the vehicle empty when it does not know its rider. For a client, someone else may have got in before the
	 * server told that this one changed seats.
	 */
	@Redirect(method = "updateEntities", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;riddenByEntity:Lnet/minecraft/entity/Entity;",
			opcode = Opcodes.PUTFIELD))
	private void version$forgetRider(final Entity vehicle, final Entity nobody) {
		if (!Boats.isNewer((World) (Object) this)) {
			vehicle.riddenByEntity = nobody;
		}
	}

	@Inject(method = "removeEntity", at = @At("HEAD"))
	private void version$leaveBoat(final Entity entity, final CallbackInfo ci) {
		Boats.leaveToOther(entity);
	}
}
