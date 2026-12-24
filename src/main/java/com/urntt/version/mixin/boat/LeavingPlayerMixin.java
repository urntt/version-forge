package com.urntt.version.mixin.boat;

import com.urntt.version.boat.Boats;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.ServerConfigurationManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla takes away what a player who leaves rides, which would be the other passenger of {@link Boats}, or their boat. */
@Mixin(ServerConfigurationManager.class)
public abstract class LeavingPlayerMixin {
	@Inject(method = "playerLoggedOut", at = @At("HEAD"))
	private void version$leaveBoat(final EntityPlayerMP player, final CallbackInfo ci) {
		Boats.leaveToOther(player);
	}
}
