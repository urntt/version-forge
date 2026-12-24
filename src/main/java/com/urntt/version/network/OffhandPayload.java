package com.urntt.version.network;

import com.urntt.version.hand.Offhand;
import com.urntt.version.hand.TwoHandedPlayer;
import java.io.IOException;
import java.util.function.Supplier;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.INetHandlerPlayServer;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C0APacketAnimation;
import net.minecraft.network.play.client.C17PacketCustomPayload;

/** What a player with the mod does with their hands that 1.8.9 has no packet for. Those for its one hand are inside. */
public final class OffhandPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:offhand";
	public static final OffhandPayload SWAP = new OffhandPayload(Kind.SWAP, null);

	private final Kind kind;
	private final Packet<INetHandlerPlayServer> packet;

	private OffhandPayload(final Kind kind, final Packet<INetHandlerPlayServer> packet) {
		this.kind = kind;
		this.packet = packet;
	}

	/** Tells the server which hand is the main one. */
	public static OffhandPayload mainHand(final boolean isLeft) {
		return new OffhandPayload(isLeft ? Kind.LEFT_HANDED : Kind.RIGHT_HANDED, null);
	}

	/** What tells the server that the offhand does what {@code packet} is about, or {@code null} if that is not about hands. */
	@SuppressWarnings("unchecked")
	public static OffhandPayload with(final Packet<?> packet) {
		for (Kind kind : Kind.values()) {
			if (kind.type != null && kind.type == packet.getClass() && isAllowed(packet)) {
				return new OffhandPayload(kind, (Packet<INetHandlerPlayServer>) packet);
			}
		}
		return null;
	}

	/** Of the payloads, only those that write into the book in the hand are about it. */
	private static boolean isAllowed(final Packet<?> packet) {
		if (!(packet instanceof C17PacketCustomPayload)) {
			return true;
		}
		String channel = ((C17PacketCustomPayload) packet).getChannelName();
		return channel.equals("MC|BEdit") || channel.equals("MC|BSign");
	}

	public void write(final PacketBuffer buffer) {
		buffer.writeByte(this.kind.ordinal());
		if (this.packet != null) {
			try {
				this.packet.writePacketData(buffer);
			} catch (IOException e) {
				throw new IllegalArgumentException("The packet cannot be written", e);
			}
		}
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static OffhandPayload read(final PacketBuffer buffer) {
		Kind kind = Kind.values()[buffer.readByte()];
		if (kind.maker == null) {
			return new OffhandPayload(kind, null);
		}
		Packet<INetHandlerPlayServer> packet = kind.maker.get();
		try {
			packet.readPacketData(buffer);
		} catch (IOException e) {
			throw new IllegalArgumentException("The packet is malformed", e);
		}
		if (!isAllowed(packet)) {
			throw new IllegalArgumentException("The packet is not about a hand");
		}
		return new OffhandPayload(kind, packet);
	}

	/** Lets {@code player} do it, on the server's thread. */
	void applyTo(final EntityPlayerMP player) {
		if (player.playerNetServerHandler == null) {
			return;
		}
		switch (this.kind) {
			case SWAP:
				Offhand.swapHands(player);
				break;
			case LEFT_HANDED:
			case RIGHT_HANDED:
				((TwoHandedPlayer) player).version$setLeftHanded(this.kind == Kind.LEFT_HANDED);
				break;
			default:
				if (Offhand.applies(player)) {
					Offhand.act(player, () -> this.packet.processPacket(player.playerNetServerHandler));
				}
				break;
		}
	}

	private enum Kind {
		SWAP(null, null),
		LEFT_HANDED(null, null),
		RIGHT_HANDED(null, null),
		USE(C08PacketPlayerBlockPlacement.class, C08PacketPlayerBlockPlacement::new),
		USE_ON_ENTITY(C02PacketUseEntity.class, C02PacketUseEntity::new),
		SWING(C0APacketAnimation.class, C0APacketAnimation::new),
		WRITE(C17PacketCustomPayload.class, C17PacketCustomPayload::new);

		private final Class<?> type;
		private final Supplier<Packet<INetHandlerPlayServer>> maker;

		Kind(final Class<?> type, final Supplier<Packet<INetHandlerPlayServer>> maker) {
			this.type = type;
			this.maker = maker;
		}
	}
}
