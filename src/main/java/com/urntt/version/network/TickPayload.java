package com.urntt.version.network;

import com.urntt.version.tick.TickRate;
import net.minecraft.network.PacketBuffer;

/** Tells a client how fast the server's worlds move, and whether they do. */
public final class TickPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:tick";

	private final float rate;
	private final boolean isFrozen;
	private final int steps;

	TickPayload(final TickRate ticks) {
		this(ticks.rate(), ticks.isFrozen(), ticks.steps());
	}

	private TickPayload(final float rate, final boolean isFrozen, final int steps) {
		this.rate = rate;
		this.isFrozen = isFrozen;
		this.steps = steps;
	}

	void write(final PacketBuffer buffer) {
		buffer.writeFloat(this.rate);
		buffer.writeBoolean(this.isFrozen);
		buffer.writeVarIntToBuffer(this.steps);
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static TickPayload read(final PacketBuffer buffer) {
		TickPayload payload = new TickPayload(buffer.readFloat(), buffer.readBoolean(), buffer.readVarIntFromBuffer());
		if (!(payload.rate >= 1.0F) || payload.steps < 0) {
			throw new IllegalArgumentException(payload.rate + " ticks per second and " + payload.steps + " steps");
		}
		return payload;
	}

	public void applyTo(final TickRate ticks) {
		ticks.set(this.rate, this.isFrozen, this.steps);
	}
}
