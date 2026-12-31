package com.urntt.version.mixin.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.C03PacketPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#RESPAWN_PROTECTION}: ends once the client is in the world. A newer client says so ({@code
 * ServerboundPlayerLoadedPacket}); one of 1.8.9 closes its loading screen when it confirms where it has appeared.
 */
@Mixin(NetHandlerPlayServer.class)
public abstract class RespawnProtectionMixin {
	@Shadow
	public EntityPlayerMP playerEntity;
	/** Whether the client has confirmed the last place that the server put it at. */
	@Shadow
	private boolean hasMoved;

	@Inject(method = "processPlayer", at = @At("RETURN"))
	private void version$endProtection(final C03PacketPlayer packet, final CallbackInfo info) {
		if (this.hasMoved && VersionRules.server(Features.RESPAWN_PROTECTION) == GameVersion.V26_4_1) {
			((RespawnedPlayerAccessor) this.playerEntity).version$setProtection(0);
		}
	}
}
