package com.urntt.version.gametest;

import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.S38PacketPlayerListItem;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ItemInWorldManager;

/** A player on the integrated server without a client. */
final class SecondPlayer {
	static final String NAME = "Other";
	/** Its hash code is the color 30c060. */
	private static final UUID ID = new UUID(0L, 0x30C060L);

	private SecondPlayer() {
	}

	/**
	 * Lets the player join and waits until the client sees them.
	 *
	 * @param prepare called on the server's thread before anyone sees the player
	 * @return the entity's id
	 */
	static int join(final ClientGameTestContext context, final Consumer<EntityPlayerMP> prepare) {
		int id = context.computeOnServer(server -> {
			EntityPlayerMP other = new EntityPlayerMP(server, world(server), new GameProfile(ID, NAME), new ItemInWorldManager(world(server)));
			NetworkManager connection = new NetworkManager(EnumPacketDirection.SERVERBOUND);
			new EmbeddedChannel(connection);
			other.playerNetServerHandler = new NetHandlerPlayServer(server, connection, other);
			player(server).playerNetServerHandler.sendPacket(new S38PacketPlayerListItem(S38PacketPlayerListItem.Action.ADD_PLAYER, other));
			prepare.accept(other);
			world(server).spawnEntityInWorld(other);
			return other.getEntityId();
		});
		context.waitFor("the other player", client -> client.theWorld.getEntityByID(id) instanceof EntityOtherPlayerMP);
		return id;
	}

	/** The player who joined with {@code id}. */
	static EntityPlayerMP get(final MinecraftServer server, final int id) {
		return (EntityPlayerMP) world(server).getEntityByID(id);
	}

	static void leave(final ClientGameTestContext context, final int id) {
		context.runOnServer(server -> {
			world(server).removePlayerEntityDangerously(get(server, id));
			world(server).playerEntities.removeIf(other -> other.getEntityId() == id);
		});
	}
}
