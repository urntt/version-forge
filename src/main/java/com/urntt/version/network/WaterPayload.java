package com.urntt.version.network;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.BlockPos;

/** Tells a client which blocks have water in them, for which 1.8.9 has no states. */
public final class WaterPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:water";

	private final Map<BlockPos, Boolean> places;

	/** @param places the places where something has changed, and whether there is water now */
	public WaterPayload(final Map<BlockPos, Boolean> places) {
		this.places = Collections.unmodifiableMap(new LinkedHashMap<>(places));
	}

	public Map<BlockPos, Boolean> places() {
		return this.places;
	}

	void write(final PacketBuffer buffer) {
		buffer.writeVarIntToBuffer(this.places.size());
		this.places.forEach((pos, isWet) -> {
			buffer.writeBlockPos(pos);
			buffer.writeBoolean(isWet);
		});
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static WaterPayload read(final PacketBuffer buffer) {
		int count = buffer.readVarIntFromBuffer();
		Map<BlockPos, Boolean> places = new LinkedHashMap<>();
		for (int i = 0; i < count; i++) {
			places.put(buffer.readBlockPos(), buffer.readBoolean());
		}
		return new WaterPayload(places);
	}
}
