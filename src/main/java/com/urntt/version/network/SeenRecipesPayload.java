package com.urntt.version.network;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.network.PacketBuffer;

/** Tells the server which of the new recipes the player has seen in the recipe book, so that it does not point them out again. */
public final class SeenRecipesPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:seen";

	private static final int MAX_NAME_LENGTH = 32767;

	private final Set<String> names;

	public SeenRecipesPayload(final Collection<String> names) {
		this.names = Collections.unmodifiableSet(new LinkedHashSet<>(names));
	}

	/** The names of {@link com.urntt.version.recipe.Unlocks}. */
	public Set<String> names() {
		return this.names;
	}

	public void write(final PacketBuffer buffer) {
		buffer.writeVarIntToBuffer(this.names.size());
		this.names.forEach(buffer::writeString);
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static SeenRecipesPayload read(final PacketBuffer buffer) {
		int count = buffer.readVarIntFromBuffer();
		Set<String> names = new LinkedHashSet<>();
		for (int i = 0; i < count; i++) {
			names.add(buffer.readStringFromBuffer(MAX_NAME_LENGTH));
		}
		return new SeenRecipesPayload(names);
	}
}
