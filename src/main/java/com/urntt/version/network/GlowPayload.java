package com.urntt.version.network;

import net.minecraft.network.PacketBuffer;

/** Tells clients in which color an entity glows, because 1.8.9's clients do not know the teams of mobs and items. */
public final class GlowPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:glow";

	private final int entityId;
	private final int color;

	/** @param color red, green, and blue */
	public GlowPayload(final int entityId, final int color) {
		this.entityId = entityId;
		this.color = color;
	}

	public int entityId() {
		return this.entityId;
	}

	public int color() {
		return this.color;
	}

	void write(final PacketBuffer buffer) {
		buffer.writeVarIntToBuffer(this.entityId);
		buffer.writeInt(this.color);
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static GlowPayload read(final PacketBuffer buffer) {
		return new GlowPayload(buffer.readVarIntFromBuffer(), buffer.readInt());
	}
}
