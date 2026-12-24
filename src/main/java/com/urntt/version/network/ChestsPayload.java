package com.urntt.version.network;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.BlockPos;

/** Tells a client which chests make up large ones, which 1.8.9 looks up itself. */
public final class ChestsPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:chests";

	private final Map<BlockPos, Integer> partners;

	/** @param partners what {@code PairedChest.version$partner} is of each chest */
	public ChestsPayload(final Map<BlockPos, Integer> partners) {
		this.partners = Collections.unmodifiableMap(new LinkedHashMap<>(partners));
	}

	public Map<BlockPos, Integer> partners() {
		return this.partners;
	}

	void write(final PacketBuffer buffer) {
		buffer.writeVarIntToBuffer(this.partners.size());
		this.partners.forEach((pos, partner) -> {
			buffer.writeBlockPos(pos);
			buffer.writeByte(partner);
		});
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static ChestsPayload read(final PacketBuffer buffer) {
		int count = buffer.readVarIntFromBuffer();
		Map<BlockPos, Integer> partners = new LinkedHashMap<>();
		for (int i = 0; i < count; i++) {
			partners.put(buffer.readBlockPos(), (int) buffer.readByte());
		}
		return new ChestsPayload(partners);
	}
}
