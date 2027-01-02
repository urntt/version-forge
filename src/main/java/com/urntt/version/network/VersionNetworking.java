package com.urntt.version.network;

import com.urntt.version.VersionMod;
import com.urntt.version.command.parse.ScoreHolders;
import com.urntt.version.command.show.BossBars;
import com.urntt.version.command.team.CollisionRule;
import com.urntt.version.command.team.TeamData;
import com.urntt.version.server.ServerRules;
import com.urntt.version.tick.ServerTicks;
import com.urntt.version.tick.Ticks;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.util.AttributeKey;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.handshake.NetworkDispatcher;

/**
 * Sends the server's versions, what players' hits are, where players are hit from, how entities move and glow, which
 * potions they carry and leave behind, which chests go together and which blocks have water in them, what is in players'
 * hands, where others and boats are, what players have achieved, and how fast the worlds move to clients that have the
 * mod. Clients without it never receive anything.
 *
 * <p>A client with the mod registers the channels: one with Forge while it logs in, and one that a proxy or protocol
 * mod translates for, such as a newer client with urntt/version, once it is in the world. The suggestions go out as
 * soon as both the player and the channels are there.
 */
public final class VersionNetworking {
	private static final String REGISTER = "REGISTER";
	/** The channels to clients, and what is set on the connection of a client that registered one. */
	private static final Map<String, AttributeKey<Boolean>> ACCEPTED = accepted(SuggestionsPayload.CHANNEL, AttackPayload.CHANNEL,
			HurtPayload.CHANNEL, MovePayload.CHANNEL, TickPayload.CHANNEL, GlowPayload.CHANNEL,
			HandsPayload.CHANNEL, LocatorPayload.CHANNEL, BoatPayload.CORRECTED_CHANNEL, AdvancementsPayload.CHANNEL,
			PotionPayload.CHANNEL, EffectsPayload.CHANNEL, CloudPayload.CHANNEL, ChestsPayload.CHANNEL, WaterPayload.CHANNEL, BossBarsPayload.CHANNEL, BiomesPayload.CHANNEL,
			StopSoundPayload.CHANNEL, CollisionsPayload.CHANNEL, HeartsPayload.CHANNEL, RecipesPayload.CHANNEL,
			SoundPayload.CHANNEL);
	/** How far away players learn about a hit; its sounds reach 16 blocks, and its particle is shown up to 32. */
	private static final double ATTACK_RANGE = 32.0;

	/** Whether the player's client runs Forge with this mod. */
	public static boolean hasMod(final EntityPlayerMP player) {
		if (player.playerNetServerHandler == null) {
			// A mod's fake player.
			return false;
		}
		NetworkManager connection = player.playerNetServerHandler.netManager;
		if (connection.isLocalChannel()) {
			return true;
		}
		// Only a client with Forge has told the server its mods.
		Channel channel = connection.channel();
		return Boolean.TRUE.equals(channel.attr(NetworkRegistry.FML_MARKER).get())
				&& channel.attr(NetworkDispatcher.FML_DISPATCHER).get().getModList().containsKey(VersionMod.MOD_ID);
	}

	/** Fired on a network thread when either side registers channels. */
	@SubscribeEvent
	public void onChannelsRegistered(final FMLNetworkEvent.CustomPacketRegistrationEvent<?> event) {
		if (!(event.handler instanceof NetHandlerPlayServer) || !event.operation.equals(REGISTER)
				|| Collections.disjoint(ACCEPTED.keySet(), event.registrations)) {
			return;
		}
		ACCEPTED.forEach((channel, accepts) -> {
			if (event.registrations.contains(channel)) {
				event.manager.channel().attr(accepts).set(true);
			}
		});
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
		if (ServerTicks.applies()) {
			sendTickRate(player);
		}
		if (!BossBars.get().of(player).isEmpty()) {
			sendBossBars(player);
		}
		Map<String, CollisionRule> rules = TeamData.collisionRules(ScoreHolders.scoreboard());
		if (!rules.isEmpty()) {
			send(player, CollisionsPayload.CHANNEL, new CollisionsPayload(rules)::write);
		}
	}

	/** Sends the running server's suggestions to {@code player}, if the player's client has the mod. */
	public static void sendSuggestions(final EntityPlayerMP player) {
		Optional<ServerRules> rules = ServerRules.current();
		if (rules.isPresent()) {
			send(player, SuggestionsPayload.CHANNEL, buffer -> SuggestionsPayload.write(buffer, rules.get().suggestions()));
		}
	}

	/** Sends the running server's suggestions to every player whose client has the mod. */
	public static void broadcastSuggestions(final MinecraftServer server) {
		for (EntityPlayerMP player : server.getConfigurationManager().getPlayerList()) {
			sendSuggestions(player);
			// They only count as long as their commands exist.
			sendBossBars(player);
		}
		broadcastCollisions(server);
	}

	private static void sendTickRate(final EntityPlayerMP player) {
		send(player, TickPayload.CHANNEL, new TickPayload(Ticks.server())::write);
	}

	/** Tells every client with the mod how fast the server's worlds move. */
	public static void broadcastTickRate(final MinecraftServer server) {
		for (EntityPlayerMP player : server.getConfigurationManager().getPlayerList()) {
			sendTickRate(player);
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

	/** Tells every client with the mod near the hit of {@code attacker}, their own too, about the hearts it costs. */
	public static void sendHearts(final EntityPlayerMP attacker, final HeartsPayload hearts) {
		for (EntityPlayerMP player : attacker.mcServer.getConfigurationManager().getPlayerList()) {
			if (player.worldObj == attacker.worldObj && player.getDistanceSq(hearts.x, hearts.y, hearts.z) < ATTACK_RANGE * ATTACK_RANGE) {
				send(player, HeartsPayload.CHANNEL, hearts::write);
			}
		}
	}

	private static void send(final EntityPlayerMP player, final AttackPayload attack) {
		send(player, AttackPayload.CHANNEL, attack::write);
	}

	/** Tells the client of {@code player}, if it has the mod, that they are hurt from {@code direction}, in degrees from their yaw. */
	public static void sendHurt(final EntityPlayerMP player, final float direction) {
		send(player, HurtPayload.CHANNEL, buffer -> HurtPayload.write(buffer, direction));
	}

	/** Tells the client of {@code player}, if it has the mod, more about how an entity moves than vanilla does. */
	public static void sendMove(final EntityPlayerMP player, final MovePayload move) {
		send(player, MovePayload.CHANNEL, move::write);
	}

	/** Tells the client of {@code player}, if it has the mod, in which color an entity glows. */
	public static void sendGlow(final EntityPlayerMP player, final GlowPayload glow) {
		send(player, GlowPayload.CHANNEL, glow::write);
	}

	/** Tells the client of {@code player}, if it has the mod, about the hands of someone they see. */
	public static void sendHands(final EntityPlayerMP player, final HandsPayload hands) {
		send(player, HandsPayload.CHANNEL, hands::write);
	}

	/** Tells the client of {@code player}, if it has the mod, where others are. */
	public static void sendWaypoints(final EntityPlayerMP player, final LocatorPayload waypoints) {
		send(player, LocatorPayload.CHANNEL, waypoints::write);
	}

	/** Tells the client of {@code player}, if it has the mod, what they have learned to craft. */
	public static void sendRecipes(final EntityPlayerMP player, final RecipesPayload recipes) {
		send(player, RecipesPayload.CHANNEL, recipes::write);
	}

	/** Whether {@link #sendRecipes} reaches the client of {@code player}. */
	public static boolean takesRecipes(final EntityPlayerMP player) {
		return accepts(player, RecipesPayload.CHANNEL);
	}

	/** Tells the client of {@code player}, who rows a newer boat, where it is. */
	public static void sendBoat(final EntityPlayerMP player, final BoatPayload boat) {
		send(player, BoatPayload.CORRECTED_CHANNEL, boat::write);
	}

	/** Tells the client of {@code player}, if it has the mod, what is new about their advancements. */
	public static void sendAdvancements(final EntityPlayerMP player, final AdvancementsPayload advancements) {
		send(player, AdvancementsPayload.CHANNEL, advancements::write);
	}

	/** Tells the client of {@code player}, if it has the mod, which potion an entity carries. */
	public static void sendPotion(final EntityPlayerMP player, final PotionPayload potion) {
		send(player, PotionPayload.CHANNEL, potion::write);
	}

	/** Tells the client of {@code player}, if it has the mod, which effects of an entity show. */
	public static void sendEffects(final EntityPlayerMP player, final EffectsPayload effects) {
		send(player, EffectsPayload.CHANNEL, effects::write);
	}

	/** Tells the client of {@code player}, if it has the mod, about a potion's cloud. */
	public static void sendCloud(final EntityPlayerMP player, final CloudPayload cloud) {
		send(player, CloudPayload.CHANNEL, cloud::write);
	}

	/** Tells the client of {@code player}, if it has the mod, which chests go together. */
	public static void sendChests(final EntityPlayerMP player, final ChestsPayload chests) {
		send(player, ChestsPayload.CHANNEL, chests::write);
	}

	/** Tells everyone who sees a chunk about its new biomes. Those without the mod only learn of them when they see it anew. */
	public static void sendBiomes(final WorldServer world, final BiomesPayload biomes) {
		for (EntityPlayer player : world.playerEntities) {
			if (world.getPlayerManager().isPlayerWatchingChunk((EntityPlayerMP) player, biomes.x, biomes.z)) {
				send((EntityPlayerMP) player, BiomesPayload.CHANNEL, biomes::write);
			}
		}
	}

	/** Lets {@code player} hear a sound, if their client has the mod and they want to. */
	public static void sendSound(final EntityPlayerMP player, final SoundPayload sound) {
		send(player, SoundPayload.CHANNEL, sound::write);
	}

	/** Lets sounds of {@code player} end. 1.8.9 itself cannot do that. */
	public static void sendStopSound(final EntityPlayerMP player, final StopSoundPayload sound) {
		send(player, StopSoundPayload.CHANNEL, sound::write);
	}

	/** Tells everyone which teams push whom. */
	public static void broadcastCollisions(final MinecraftServer server) {
		CollisionsPayload collisions = new CollisionsPayload(TeamData.collisionRules(ScoreHolders.scoreboard()));
		server.getConfigurationManager().getPlayerList().forEach(player -> send(player, CollisionsPayload.CHANNEL, collisions::write));
	}

	/** Tells {@code player} about all bars that commands have made for them. */
	public static void sendBossBars(final EntityPlayerMP player) {
		send(player, BossBarsPayload.CHANNEL, BossBarsPayload.of(BossBars.get().of(player))::write);
	}

	/** Tells the client of {@code player}, if it has the mod, which blocks have water in them. */
	public static void sendWater(final EntityPlayerMP player, final WaterPayload water) {
		send(player, WaterPayload.CHANNEL, water::write);
	}

	/** Whether {@link #sendCloud} reaches the client of {@code player}. */
	public static boolean takesClouds(final EntityPlayerMP player) {
		return accepts(player, CloudPayload.CHANNEL);
	}

	private static boolean accepts(final EntityPlayerMP player, final String channel) {
		// A mod's fake player has no connection.
		NetworkManager connection = player.playerNetServerHandler == null ? null : player.playerNetServerHandler.netManager;
		return connection != null && connection.channel() != null
				&& Boolean.TRUE.equals(connection.channel().attr(ACCEPTED.get(channel)).get());
	}

	/** Sends a payload to {@code player}, if their client takes the channel. */
	private static void send(final EntityPlayerMP player, final String channel, final Consumer<PacketBuffer> writer) {
		if (accepts(player, channel)) {
			PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
			writer.accept(buffer);
			player.playerNetServerHandler.sendPacket(new S3FPacketCustomPayload(channel, buffer));
		}
	}

	private static Map<String, AttributeKey<Boolean>> accepted(final String... channels) {
		Map<String, AttributeKey<Boolean>> accepted = new LinkedHashMap<>();
		for (String channel : channels) {
			accepted.put(channel, AttributeKey.valueOf("version:accepts:" + channel));
		}
		return Collections.unmodifiableMap(accepted);
	}

	/** The channels this side offers clients with the mod. */
	public static Collection<String> channels() {
		return ACCEPTED.keySet();
	}
}
