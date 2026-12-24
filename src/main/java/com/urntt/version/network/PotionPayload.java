package com.urntt.version.network;

import java.io.IOException;
import java.io.UncheckedIOException;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;

/** Tells clients which tipped arrow or lingering potion an arrow or a thrown potion is, or that it no longer is one. */
public final class PotionPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:potion";

	private final int entityId;
	private final ItemStack potion;

	/** @param potion {@code null} for an ordinary arrow or potion */
	public PotionPayload(final int entityId, final ItemStack potion) {
		this.entityId = entityId;
		this.potion = potion;
	}

	public int entityId() {
		return this.entityId;
	}

	public ItemStack potion() {
		return this.potion;
	}

	void write(final PacketBuffer buffer) {
		buffer.writeVarIntToBuffer(this.entityId);
		buffer.writeItemStackToBuffer(this.potion);
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static PotionPayload read(final PacketBuffer buffer) {
		int entityId = buffer.readVarIntFromBuffer();
		try {
			return new PotionPayload(entityId, buffer.readItemStackFromBuffer());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
