package com.urntt.version.mixin.client.network;

import com.urntt.version.client.ClientProxy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reports when a server names itself: behind a proxy, a player gets to another server without a new connection. */
@Mixin(NetHandlerPlayClient.class)
public abstract class ServerBrandMixin {
	@Shadow
	private Minecraft gameController;

	/**
	 * Vanilla calls this twice: on the network thread, and then on the client thread for the work. The first call keeps
	 * the order of what the server sends, which the mod's own payloads arrive in.
	 */
	@Inject(method = "handleCustomPayload", at = @At("HEAD"))
	private void version$onServerNamed(final S3FPacketCustomPayload packet, final CallbackInfo ci) {
		if ("MC|Brand".equals(packet.getChannelName()) && !this.gameController.isCallingFromMinecraftThread()) {
			ClientProxy.events().onServerNamed();
		}
	}
}
