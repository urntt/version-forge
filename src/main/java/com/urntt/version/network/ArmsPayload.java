package com.urntt.version.network;

import com.urntt.version.hand.TwoHandedPlayer;
import net.minecraft.network.PacketBuffer;

/**
 * How another player acts with their arms, from a newer server with urntt/version. What their offhand holds comes in a
 * packet of the game, so that ViaVersion translates it: that of the main hand, for an entity number that no entity has
 * ({@link #holder}). Servers with this mod send {@link HandsPayload} instead.
 */
public final class ArmsPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:arms";

	private final int entityId;
	private final int flags;

	private ArmsPayload(final int entityId, final int flags) {
		this.entityId = entityId;
		this.flags = flags;
	}

	/** The number of the player whose offhand holds what the game's packet says that the entity {@code number} holds, which is negative. */
	public static int holder(final int number) {
		return -1 - number;
	}

	public int entityId() {
		return this.entityId;
	}

	public void applyTo(final TwoHandedPlayer player) {
		HandsPayload.apply(this.flags, player);
	}

	/** Reads what {@code ArmsPayload} of urntt/version writes. */
	public static ArmsPayload read(final PacketBuffer buffer) {
		return new ArmsPayload(buffer.readVarIntFromBuffer(), buffer.readByte());
	}
}
