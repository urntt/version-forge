package com.urntt.version.mixin.client.boat;

import com.urntt.version.boat.Boats;
import com.urntt.version.boat.RowedBoat;
import net.minecraft.entity.item.EntityBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What the server tells of newer boats, for {@link RowedBoat}. */
@Mixin(EntityBoat.class)
public abstract class BoatPacketsMixin {
	@Inject(method = "setPositionAndRotation2", at = @At("HEAD"), cancellable = true)
	private void version$follow(final double x, final double y, final double z, final float yaw, final float pitch, final int ticks,
			final boolean isTeleport, final CallbackInfo ci) {
		EntityBoat self = (EntityBoat) (Object) this;
		if (Boats.isNewer(self.worldObj)) {
			RowedBoat.of(self).follow(x, y, z, yaw);
			ci.cancel();
		}
	}

	/** The server's boat stands still while it only does what the player who rows it says. */
	@Inject(method = "setVelocity", at = @At("HEAD"), cancellable = true)
	private void version$ignoreRest(final double x, final double y, final double z, final CallbackInfo ci) {
		EntityBoat self = (EntityBoat) (Object) this;
		if (x == 0.0 && y == 0.0 && z == 0.0 && Boats.isNewer(self.worldObj) && RowedBoat.of(self).isOwn()) {
			ci.cancel();
		}
	}
}
