package com.urntt.version.network;

import net.minecraft.network.PacketBuffer;

/** A sound that 1.8.9 does not play, for clients with the mod, as 26.4.1's {@code ClientboundSoundPacket}. */
public final class SoundPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:sound";
	private static final int LONGEST_NAME = 256;
	/** Places are told in eighths of a block. */
	private static final double PRECISION = 8.0;

	private final String name;
	private final double x;
	private final double y;
	private final double z;
	private final float volume;
	private final float pitch;

	/** @param name the sound's name in the newer release, or one of 1.8.9's with {@code minecraft:} */
	public SoundPayload(final String name, final double x, final double y, final double z, final float volume, final float pitch) {
		this.name = name;
		this.x = x;
		this.y = y;
		this.z = z;
		this.volume = volume;
		this.pitch = pitch;
	}

	public String name() {
		return this.name;
	}

	public double x() {
		return this.x;
	}

	public double y() {
		return this.y;
	}

	public double z() {
		return this.z;
	}

	public float volume() {
		return this.volume;
	}

	public float pitch() {
		return this.pitch;
	}

	public void write(final PacketBuffer buffer) {
		buffer.writeString(this.name);
		buffer.writeInt((int) Math.floor(this.x * PRECISION));
		buffer.writeInt((int) Math.floor(this.y * PRECISION));
		buffer.writeInt((int) Math.floor(this.z * PRECISION));
		buffer.writeFloat(this.volume);
		buffer.writeFloat(this.pitch);
	}

	/** @throws RuntimeException if the packet is not one that {@link #write} makes */
	public static SoundPayload read(final PacketBuffer buffer) {
		return new SoundPayload(buffer.readStringFromBuffer(LONGEST_NAME), buffer.readInt() / PRECISION, buffer.readInt() / PRECISION,
				buffer.readInt() / PRECISION, buffer.readFloat(), buffer.readFloat());
	}
}
