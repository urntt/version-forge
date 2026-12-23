package com.urntt.version.network;

import com.urntt.version.server.ServerRules;
import io.netty.buffer.Unpooled;
import io.netty.util.AttributeKey;
import java.util.Optional;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

/**
 * Sends the server's versions to clients that have the mod. Clients without it never receive anything.
 *
 * <p>A client with the mod registers the channel: one with Forge while it logs in, and one that a proxy or protocol
 * mod translates for, such as a newer client with urntt/version, once it is in the world. The suggestions go out as
 * soon as both the player and the channel are there.
 */
public final class VersionNetworking {
	private static final String REGISTER = "REGISTER";
	/** Set on the connection of a client that registered the channel. */
	private static final AttributeKey<Boolean> ACCEPTS_SUGGESTIONS = AttributeKey.valueOf("version:accepts_suggestions");

	/** Fired on a network thread when either side registers channels. */
	@SubscribeEvent
	public void onChannelsRegistered(final FMLNetworkEvent.CustomPacketRegistrationEvent<?> event) {
		if (!(event.handler instanceof NetHandlerPlayServer) || !event.operation.equals(REGISTER)
				|| !event.registrations.contains(SuggestionsPayload.CHANNEL)) {
			return;
		}
		event.manager.channel().attr(ACCEPTS_SUGGESTIONS).set(true);
		EntityPlayerMP player = ((NetHandlerPlayServer) event.handler).playerEntity;
		MinecraftServer server = player.mcServer;
		server.addScheduledTask(() -> {
			// A client that is still logging in receives them when it is done.
			if (server.getConfigurationManager().getPlayerList().contains(player)) {
				sendSuggestions(player);
			}
		});
	}

	@SubscribeEvent
	public void onPlayerLoggedIn(final PlayerEvent.PlayerLoggedInEvent event) {
		if (event.player instanceof EntityPlayerMP) {
			sendSuggestions((EntityPlayerMP) event.player);
		}
	}

	/** Sends the running server's suggestions to {@code player}, if the player's client has the mod. */
	public static void sendSuggestions(final EntityPlayerMP player) {
		Optional<ServerRules> rules = ServerRules.current();
		if (rules.isPresent() && acceptsSuggestions(player)) {
			PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
			SuggestionsPayload.write(buffer, rules.get().suggestions());
			player.playerNetServerHandler.sendPacket(new S3FPacketCustomPayload(SuggestionsPayload.CHANNEL, buffer));
		}
	}

	/** Sends the running server's suggestions to every player whose client has the mod. */
	public static void broadcastSuggestions(final MinecraftServer server) {
		for (EntityPlayerMP player : server.getConfigurationManager().getPlayerList()) {
			sendSuggestions(player);
		}
	}

	private static boolean acceptsSuggestions(final EntityPlayerMP player) {
		// A mod's fake player has no connection.
		NetworkManager connection = player.playerNetServerHandler == null ? null : player.playerNetServerHandler.netManager;
		return connection != null && connection.channel() != null
				&& Boolean.TRUE.equals(connection.channel().attr(ACCEPTS_SUGGESTIONS).get());
	}
}
