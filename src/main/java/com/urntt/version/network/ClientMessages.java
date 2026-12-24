package com.urntt.version.network;

import com.urntt.version.VersionMod;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Hears what clients with the mod tell the server. */
public final class ClientMessages {
	private static final Logger LOGGER = LogManager.getLogger(VersionMod.MOD_ID);

	private ClientMessages() {
	}

	/** Called on both sides while the game starts. */
	public static void register() {
		NetworkRegistry.INSTANCE.newEventDrivenChannel(OffhandPayload.CHANNEL).register(new ClientMessages());
	}

	/** Fired on a network thread. The server handles 1.8.9's packets in the same queue, so all keep their order. */
	@SubscribeEvent
	public void onPayload(final FMLNetworkEvent.ServerCustomPacketEvent event) {
		EntityPlayerMP player = ((NetHandlerPlayServer) event.handler).playerEntity;
		try {
			OffhandPayload payload = OffhandPayload.read(new PacketBuffer(event.packet.payload()));
			// The player may be another one by then, after a respawn.
			player.mcServer.addScheduledTask(() -> payload.applyTo(((NetHandlerPlayServer) event.handler).playerEntity));
		} catch (RuntimeException e) {
			LOGGER.warn("Ignored a malformed payload from {}", player.getName(), e);
		}
	}
}
