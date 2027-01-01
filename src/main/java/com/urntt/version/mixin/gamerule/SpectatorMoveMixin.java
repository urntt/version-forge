package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.SpectatorChunks;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The game looks for the lava and the water that a player is in whenever they move. That loads nothing for those whom {@link SpectatorChunks} ignores. */
@Mixin(NetHandlerPlayServer.class)
public abstract class SpectatorMoveMixin {
	@Redirect(method = "processPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayerMP;onUpdateEntity()V"))
	private void version$updateAnywhere(final EntityPlayerMP player) {
		SpectatorChunks.withoutLoading(player, player::onUpdateEntity);
	}

	@Redirect(method = "processPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayerMP;addMovementStat(DDD)V"))
	private void version$countAnywhere(final EntityPlayerMP player, final double x, final double y, final double z) {
		SpectatorChunks.withoutLoading(player, () -> player.addMovementStat(x, y, z));
	}
}
