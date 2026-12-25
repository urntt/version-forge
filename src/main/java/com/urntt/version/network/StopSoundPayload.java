package com.urntt.version.network;

import net.minecraft.network.PacketBuffer;

/** Lets sounds of a player end, as 26.4.1's {@code ClientboundStopSoundPacket}. */
public final class StopSoundPayload {
	public static final String CHANNEL = "version:stop_sound";
	private static final int LONGEST_NAME = 32767;

	/** The name of a volume, empty for all of them. */
	public final String source;
	/** The name of a sound, empty for all of them. */
	public final String sound;

	public StopSoundPayload(final String source, final String sound) {
		this.source = source;
		this.sound = sound;
	}

	public void write(final PacketBuffer buffer) {
		buffer.writeString(this.source);
		buffer.writeString(this.sound);
	}

	/** @throws RuntimeException if the packet is not one that {@link #write} makes */
	public static StopSoundPayload read(final PacketBuffer buffer) {
		return new StopSoundPayload(buffer.readStringFromBuffer(LONGEST_NAME), buffer.readStringFromBuffer(LONGEST_NAME));
	}
}
