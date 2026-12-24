package com.urntt.version.mixin.boat;

import com.urntt.version.boat.Boats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What the passengers of {@link Boats} and what they ride have in common. */
@Mixin(Entity.class)
public abstract class PassengerMixin {
	/** Some mobs have their own idea of where whoever rides on them is. */
	@Redirect(method = "updateRidden", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;updateRiderPosition()V"))
	private void version$sit(final Entity carrier) {
		if (!Boats.seat(carrier)) {
			carrier.updateRiderPosition();
		}
	}

	@Inject(method = "updateRiderPosition", at = @At("HEAD"), cancellable = true)
	private void version$seat(final CallbackInfo ci) {
		if (Boats.seat((Entity) (Object) this)) {
			ci.cancel();
		}
	}

	/** Vanilla makes the vehicle that an entity leaves empty, even if someone else has entered it by then. */
	@Redirect(method = "mountEntity", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;riddenByEntity:Lnet/minecraft/entity/Entity;",
			opcode = Opcodes.PUTFIELD))
	private void version$changeRider(final Entity vehicle, final Entity rider) {
		Boats.changeRider(vehicle, (Entity) (Object) this, rider);
	}

	@Inject(method = "setDead", at = @At("RETURN"))
	private void version$leave(final CallbackInfo ci) {
		Entity self = (Entity) (Object) this;
		if (self instanceof EntityBoat && !self.worldObj.isRemote && Boats.isNewer(self.worldObj)) {
			Boats.empty((EntityBoat) self);
		}
		Boats.leaveToOther(self);
	}

	@Inject(method = "applyEntityCollision", at = @At("HEAD"), cancellable = true)
	private void version$leaveAlone(final Entity other, final CallbackInfo ci) {
		if (Boats.ignores((Entity) (Object) this, other)) {
			ci.cancel();
		}
	}
}
