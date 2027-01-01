package com.urntt.version.network;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.network.PacketBuffer;

/** Tells a client whether its player can only make what they know, and what that is. */
public final class RecipesPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:recipes";

	private static final int MAX_NAME_LENGTH = 32767;

	private final boolean isLimited;
	private final Set<String> names;

	public RecipesPayload(final boolean isLimited, final Collection<String> names) {
		this.isLimited = isLimited;
		this.names = Collections.unmodifiableSet(new LinkedHashSet<>(names));
	}

	public boolean isLimited() {
		return this.isLimited;
	}

	/** The names of {@link com.urntt.version.recipe.Unlocks}. */
	public Set<String> names() {
		return this.names;
	}

	void write(final PacketBuffer buffer) {
		buffer.writeBoolean(this.isLimited);
		buffer.writeVarIntToBuffer(this.names.size());
		this.names.forEach(buffer::writeString);
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static RecipesPayload read(final PacketBuffer buffer) {
		boolean isLimited = buffer.readBoolean();
		int count = buffer.readVarIntFromBuffer();
		Set<String> names = new LinkedHashSet<>();
		for (int i = 0; i < count; i++) {
			names.add(buffer.readStringFromBuffer(MAX_NAME_LENGTH));
		}
		return new RecipesPayload(isLimited, names);
	}
}
