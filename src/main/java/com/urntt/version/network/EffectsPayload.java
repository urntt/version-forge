package com.urntt.version.network;

import net.minecraft.network.PacketBuffer;

/** Tells clients which effects of an entity show, because 1.8.9 only tells them the color that all have together. */
public final class EffectsPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:effects";
	/** As many as there are numbers for effects. */
	private static final int MOST = 256;

	private final int entityId;
	private final int[] effects;

	/** @param effects their numbers, or none if there are fewer than two */
	public EffectsPayload(final int entityId, final int[] effects) {
		this.entityId = entityId;
		this.effects = effects;
	}

	public int entityId() {
		return this.entityId;
	}

	public int[] effects() {
		return this.effects;
	}

	void write(final PacketBuffer buffer) {
		buffer.writeVarIntToBuffer(this.entityId);
		buffer.writeVarIntToBuffer(this.effects.length);
		for (int effect : this.effects) {
			buffer.writeVarIntToBuffer(effect);
		}
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static EffectsPayload read(final PacketBuffer buffer) {
		int entityId = buffer.readVarIntFromBuffer();
		int count = buffer.readVarIntFromBuffer();
		if (count < 0 || count > MOST) {
			throw new IllegalArgumentException("An entity cannot have " + count + " effects");
		}
		int[] effects = new int[count];
		for (int i = 0; i < count; i++) {
			effects[i] = buffer.readVarIntFromBuffer();
		}
		return new EffectsPayload(entityId, effects);
	}
}
