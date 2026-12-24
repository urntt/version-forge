package com.urntt.version.mixin.boat;

import com.urntt.version.boat.Boats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.util.Vec3;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** How players and mobs leave {@link Boats}. */
@Mixin(EntityLivingBase.class)
public abstract class LivingPassengerMixin {
	/** The boat that the first passenger leaves to the second one, or {@code null}. */
	@Unique
	private EntityBoat version$leftBoat;

	@Inject(method = "mountEntity", at = @At("HEAD"))
	private void version$startToLeave(final Entity vehicle, final CallbackInfo ci) {
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		if (!self.worldObj.isRemote && self.riddenByEntity != null && self.ridingEntity instanceof EntityBoat && vehicle != self.ridingEntity) {
			this.version$leftBoat = Boats.of(self);
		}
	}

	@Inject(method = "mountEntity", at = @At("RETURN"))
	private void version$leave(final Entity vehicle, final CallbackInfo ci) {
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		EntityBoat boat = this.version$leftBoat;
		this.version$leftBoat = null;
		if (boat != null && self.ridingEntity != boat && self.riddenByEntity != null) {
			self.riddenByEntity.mountEntity(boat);
		}
	}

	@Redirect(method = "mountEntity", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;riddenByEntity:Lnet/minecraft/entity/Entity;",
			opcode = Opcodes.PUTFIELD))
	private void version$changeRider(final Entity vehicle, final Entity rider) {
		Boats.changeRider(vehicle, (Entity) (Object) this, rider);
	}

	@Inject(method = "dismountEntity", at = @At("HEAD"), cancellable = true)
	private void version$getOut(final Entity vehicle, final CallbackInfo ci) {
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		EntityBoat boat = Boats.of(self);
		if (boat != null) {
			Vec3 place = Boats.exit(self, boat);
			self.setPositionAndUpdate(place.xCoord, place.yCoord, place.zCoord);
			ci.cancel();
		}
	}
}
