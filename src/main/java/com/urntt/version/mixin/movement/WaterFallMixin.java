package com.urntt.version.mixin.movement;

import com.urntt.version.feature.Features;
import com.urntt.version.movement.WaterPath;
import net.minecraft.entity.player.EntityPlayerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** {@link Features#WATER_FALL}. The server counts a player's fall with each packet about their movement. */
@Mixin(EntityPlayerMP.class)
public abstract class WaterFallMixin {
	/** Neither the fall so far nor this movement counts if it went through water. */
	@ModifyVariable(method = "handleFalling", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private double version$forgetFall(final double y) {
		EntityPlayerMP player = (EntityPlayerMP) (Object) this;
		if (!WaterPath.endsFall(player)) {
			return y;
		}
		player.fallDistance = 0.0F;
		return 0.0;
	}
}
