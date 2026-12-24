package com.urntt.version.mixin.boat;

import com.urntt.version.boat.Boats;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.stats.StatList;
import net.minecraft.util.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The way that the second passenger of {@link Boats} goes counts as one by boat too. */
@Mixin(EntityPlayer.class)
public abstract class BoatTravelMixin {
	@Unique
	private static final double version$CENTIMETERS = 100.0;

	@Inject(method = "addMountedMovementStat", at = @At("HEAD"))
	private void version$countWay(final double x, final double y, final double z, final CallbackInfo ci) {
		EntityPlayer self = (EntityPlayer) (Object) this;
		if (Boats.of(self) != null && !(self.ridingEntity instanceof EntityBoat)) {
			int way = (int) Math.round(MathHelper.sqrt_double(x * x + y * y + z * z) * version$CENTIMETERS);
			if (way > 0) {
				self.addStat(StatList.distanceByBoatStat, way);
			}
		}
	}
}
