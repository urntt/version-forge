package com.urntt.version.mixin.client.boat;

import com.urntt.version.boat.ColumnBoat;
import com.urntt.version.feature.Features;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#BUBBLE_COLUMNS}: whoever rows a boat hears from the server that a column throws it up. */
@Mixin(Entity.class)
public abstract class ColumnBoatStatusMixin {
	@Inject(method = "handleStatusUpdate", at = @At("HEAD"))
	private void version$leaveColumn(final byte status, final CallbackInfo ci) {
		if ((Object) this instanceof EntityBoat) {
			ColumnBoat.of((EntityBoat) (Object) this).onStatus(status);
		}
	}
}
