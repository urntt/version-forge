package com.urntt.version.network;

import com.urntt.version.feature.GameVersion;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.PacketBuffer;

/**
 * The payload a server with the mod sends to a client with the mod when the player joins and whenever its versions
 * change: the version id of every suggested feature, by feature id. A client treats a server as one with the mod once
 * it receives this payload.
 *
 * <p>The channel and the format are those of urntt/version, the mod for the newest release, so that both mods
 * understand each other when a proxy or a protocol mod translates between the versions.
 */
public final class SuggestionsPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:suggestions";
	/** The longest id that is read, far above any real one. */
	private static final int MAX_ID_LENGTH = 256;
	/** What urntt/version calls the release it runs on, which is the newest one. */
	private static final String CURRENT = "current";

	private SuggestionsPayload() {
	}

	/** Writes the number of features, then each feature's id and its version's id. */
	public static void write(final PacketBuffer buffer, final Map<String, String> versions) {
		buffer.writeVarIntToBuffer(versions.size());
		for (Map.Entry<String, String> entry : versions.entrySet()) {
			buffer.writeString(entry.getKey());
			buffer.writeString(entry.getValue());
		}
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static Map<String, String> read(final PacketBuffer buffer) {
		Map<String, String> versions = new LinkedHashMap<>();
		for (int left = buffer.readVarIntFromBuffer(); left > 0; left--) {
			String feature = buffer.readStringFromBuffer(MAX_ID_LENGTH);
			String version = buffer.readStringFromBuffer(MAX_ID_LENGTH);
			versions.put(feature, version.equals(CURRENT) ? GameVersion.V26_4_1.id() : version);
		}
		return versions;
	}
}
