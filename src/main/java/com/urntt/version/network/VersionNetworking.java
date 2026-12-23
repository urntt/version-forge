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
 * Sends the server's versions, and what players' hits are, to clients that have the mod. Clients without it never receive
 * anything.
 *
 * <p>A client with the mod registers the channels: one with Forge while it logs in, and one that a proxy or protocol
 * mod translates for, such as a newer client with urntt/version, once it is in the world. The suggestions go out as
 * soon as both the player and the channels are there.
 */
public final class VersionNetworking {
	private static final String REGISTER = "REGISTER";
	/** Set on the connection of a client that registered the channel. */
	private static final AttributeKey<Boolean> ACCEPTS_SUGGESTIONS = AttributeKey.valueOf("version:accepts_suggestions");
	/** Set on the connection of a client that registered the channel for hits. */
	private static final AttributeKey<Boolean> ACCEPTS_ATTACKS = AttributeKey.valueOf("version:accepts_attacks");
	/** How far away players learn about a hit; its sounds reach 16 blocks, and its particle is shown up to 32. */
	private static final double ATTACK_RANGE = 32.0;

	/** Fired on a network thread when either side registers channels. */
	@SubscribeEvent
	public void onChannelsRegistered(final FMLNetworkEvent.CustomPacketRegistrationEvent<?> event) {
		boolean suggestions = event.registrations.contains(SuggestionsPayload.CHANNEL);
		boolean attacks = event.registrations.contains(AttackPayload.CHANNEL);
		if (!(event.handler instanceof NetHandlerPlayServer) || !event.operation.equals(REGISTER) || !suggestions && !attacks) {
			return;
		}
		if (suggestions) {
			event.manager.channel().attr(ACCEPTS_SUGGESTIONS).set(true);
		}
		if (attacks) {
			event.manager.channel().attr(ACCEPTS_ATTACKS).set(true);
		}
		EntityPlayerMP player = ((NetHandlerPlayServer) event.handler).playerEntity;
		MinecraftServer server = player.mcServer;
		server.addScheduledTask(() -> {
			// A client that is still logging in receives them when it is done.
			if (server.getConfigurationManager().getPlayerList().contains(player)) {
				greet(player);
			}
		});
	}

	@SubscribeEvent
	public void onPlayerLoggedIn(final PlayerEvent.PlayerLoggedInEvent event) {
		if (event.player instanceof EntityPlayerMP) {
			greet((EntityPlayerMP) event.player);
		}
	}

	/** Tells the client of a player who joined what it has to know about the server, if it has the mod. */
	private static void greet(final EntityPlayerMP player) {
		sendSuggestions(player);
		send(player, AttackPayload.HELLO);
	}

	/** Sends the running server's suggestions to {@code player}, if the player's client has the mod. */
	public static void sendSuggestions(final EntityPlayerMP player) {
		Optional<ServerRules> rules = ServerRules.current();
		if (rules.isPresent() && accepts(player, ACCEPTS_SUGGESTIONS)) {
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

	/** Tells every client with the mod near {@code attacker}, their own too, about their hit. */
	public static void sendAttack(final EntityPlayerMP attacker, final AttackPayload attack) {
		for (EntityPlayerMP player : attacker.mcServer.getConfigurationManager().getPlayerList()) {
			if (player.worldObj == attacker.worldObj && player.getDistanceSqToEntity(attacker) < ATTACK_RANGE * ATTACK_RANGE) {
				send(player, attack);
			}
		}
	}

	private static void send(final EntityPlayerMP player, final AttackPayload attack) {
		if (accepts(player, ACCEPTS_ATTACKS)) {
			PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
			attack.write(buffer);
			player.playerNetServerHandler.sendPacket(new S3FPacketCustomPayload(AttackPayload.CHANNEL, buffer));
		}
	}

	private static boolean accepts(final EntityPlayerMP player, final AttributeKey<Boolean> channel) {
		// A mod's fake player has no connection.
		NetworkManager connection = player.playerNetServerHandler == null ? null : player.playerNetServerHandler.netManager;
		return connection != null && connection.channel() != null
				&& Boolean.TRUE.equals(connection.channel().attr(channel).get());
	}
}
