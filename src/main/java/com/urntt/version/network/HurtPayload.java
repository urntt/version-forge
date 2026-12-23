package com.urntt.version.network;

import net.minecraft.network.PacketBuffer;

/** Tells the client of a hurt player where the hit came from, which 1.8.9 keeps on the server. */
public final class HurtPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:hurt";

	private HurtPayload() {
	}

	/** @param direction in degrees from where the player looked */
	static void write(final PacketBuffer buffer, final float direction) {
		buffer.writeFloat(direction);
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static float read(final PacketBuffer buffer) {
		return buffer.readFloat();
	}
}
