package com.urntt.version.network;

import com.urntt.version.feature.Features;
import net.minecraft.network.PacketBuffer;

/** Server-to-client payload telling that a player's hit makes hearts jump out of its target, see {@link Features#DAMAGE_HEARTS}. */
public final class HeartsPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:hearts";

	/** The middle of the target. */
	public final double x;
	public final double y;
	public final double z;
	public final int count;

	public HeartsPayload(final double x, final double y, final double z, final int count) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.count = count;
	}

	public void write(final PacketBuffer buffer) {
		buffer.writeDouble(this.x);
		buffer.writeDouble(this.y);
		buffer.writeDouble(this.z);
		buffer.writeVarIntToBuffer(this.count);
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static HeartsPayload read(final PacketBuffer buffer) {
		return new HeartsPayload(buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readVarIntFromBuffer());
	}
}
