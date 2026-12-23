package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link NewerGameRule#PVP}: players cannot hurt each other while either it or the server's setting is off. */
@Mixin(EntityPlayerMP.class)
public abstract class PvpMixin {
	@Redirect(method = "canPlayersAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;isPVPEnabled()Z"))
	private boolean version$allowPvp(final MinecraftServer server) {
		return server.isPVPEnabled() && NewerGameRule.PVP.isOn(((EntityPlayerMP) (Object) this).worldObj);
	}
}
