package com.urntt.version.network;

import net.minecraft.network.PacketBuffer;

/** The biomes of a chunk that clients already know, after {@code /fillbiome} has changed them. */
public final class BiomesPayload {
	public static final String CHANNEL = "version:biomes";
	private static final int COLUMNS = 256;

	public final int x;
	public final int z;
	/** As a chunk has them. */
	public final byte[] biomes;

	public BiomesPayload(final int x, final int z, final byte[] biomes) {
		this.x = x;
		this.z = z;
		this.biomes = biomes;
	}

	public void write(final PacketBuffer buffer) {
		buffer.writeInt(this.x);
		buffer.writeInt(this.z);
		buffer.writeBytes(this.biomes);
	}

	/** @throws RuntimeException if the packet is not one that {@link #write} makes */
	public static BiomesPayload read(final PacketBuffer buffer) {
		int x = buffer.readInt();
		int z = buffer.readInt();
		byte[] biomes = new byte[COLUMNS];
		buffer.readBytes(biomes);
		return new BiomesPayload(x, z, biomes);
	}
}
