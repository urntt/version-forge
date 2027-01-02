package com.urntt.version.network;

import com.urntt.version.VersionMod;
import com.urntt.version.boat.Boats;
import com.urntt.version.boat.RowedBoat;
import com.urntt.version.recipe.KnownRecipes;
import net.minecraft.entity.item.EntityBoat;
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
		ClientMessages messages = new ClientMessages();
		for (String channel : new String[] {OffhandPayload.CHANNEL, BoatPayload.ROWED_CHANNEL, SeenRecipesPayload.CHANNEL}) {
			NetworkRegistry.INSTANCE.newEventDrivenChannel(channel).register(messages);
		}
	}

	/** Fired on a network thread. The server handles 1.8.9's packets in the same queue, so all keep their order. */
	@SubscribeEvent
	public void onPayload(final FMLNetworkEvent.ServerCustomPacketEvent event) {
		NetHandlerPlayServer connection = (NetHandlerPlayServer) event.handler;
		PacketBuffer buffer = new PacketBuffer(event.packet.payload());
		try {
			// The player may be another one when the server gets to it, after a respawn.
			if (event.packet.channel().equals(BoatPayload.ROWED_CHANNEL)) {
				BoatPayload boat = BoatPayload.read(buffer);
				connection.playerEntity.mcServer.addScheduledTask(() -> moveBoat(connection.playerEntity, boat));
			} else if (event.packet.channel().equals(SeenRecipesPayload.CHANNEL)) {
				SeenRecipesPayload recipes = SeenRecipesPayload.read(buffer);
				connection.playerEntity.mcServer.addScheduledTask(() -> KnownRecipes.of(connection.playerEntity).onSeen(recipes.names()));
			} else {
				OffhandPayload payload = OffhandPayload.read(buffer);
				connection.playerEntity.mcServer.addScheduledTask(() -> payload.applyTo(connection.playerEntity));
			}
		} catch (RuntimeException e) {
			LOGGER.warn("Ignored a malformed payload from {}", connection.playerEntity.getName(), e);
		}
	}

	private static void moveBoat(final EntityPlayerMP player, final BoatPayload told) {
		if (player.ridingEntity instanceof EntityBoat && Boats.of(player) != null && player.ridingEntity.riddenByEntity == player) {
			RowedBoat.of((EntityBoat) player.ridingEntity).onRowed(player, told);
		}
	}
}
