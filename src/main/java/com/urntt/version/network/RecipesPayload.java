package com.urntt.version.network;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.network.PacketBuffer;

/**
 * Tells a client what its player has learned to make, and whether they can only make that. It goes out as a whole when the
 * player joins and when they forget something, and with the new recipes only when they learn more.
 */
public final class RecipesPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:recipes";

	private static final int MAX_NAME_LENGTH = 32767;
	private static final int UNSEEN = 1;
	private static final int NEWS = 2;

	private final boolean isLimited;
	private final boolean isWhole;
	private final Set<String> names;
	private final Set<String> unseen;
	private final Set<String> news;

	/**
	 * @param isWhole whether the client should forget what it was told before
	 * @param names the names of {@link com.urntt.version.recipe.Unlocks}
	 * @param unseen those of them that the player has not seen in the recipe book yet
	 * @param news those of them that a message should tell of
	 */
	public RecipesPayload(final boolean isLimited, final boolean isWhole, final Collection<String> names, final Collection<String> unseen,
			final Collection<String> news) {
		this.isLimited = isLimited;
		this.isWhole = isWhole;
		this.names = copy(names);
		this.unseen = copy(unseen);
		this.news = copy(news);
	}

	private static Set<String> copy(final Collection<String> names) {
		return Collections.unmodifiableSet(new LinkedHashSet<>(names));
	}

	public boolean isLimited() {
		return this.isLimited;
	}

	public boolean isWhole() {
		return this.isWhole;
	}

	public Set<String> names() {
		return this.names;
	}

	public Set<String> unseen() {
		return this.unseen;
	}

	public Set<String> news() {
		return this.news;
	}

	void write(final PacketBuffer buffer) {
		buffer.writeBoolean(this.isLimited);
		buffer.writeBoolean(this.isWhole);
		buffer.writeVarIntToBuffer(this.names.size());
		for (String name : this.names) {
			buffer.writeString(name);
			buffer.writeByte((this.unseen.contains(name) ? UNSEEN : 0) | (this.news.contains(name) ? NEWS : 0));
		}
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static RecipesPayload read(final PacketBuffer buffer) {
		boolean isLimited = buffer.readBoolean();
		boolean isWhole = buffer.readBoolean();
		int count = buffer.readVarIntFromBuffer();
		Set<String> names = new LinkedHashSet<>();
		Set<String> unseen = new LinkedHashSet<>();
		Set<String> news = new LinkedHashSet<>();
		for (int i = 0; i < count; i++) {
			String name = buffer.readStringFromBuffer(MAX_NAME_LENGTH);
			int marks = buffer.readByte();
			names.add(name);
			if ((marks & UNSEEN) != 0) {
				unseen.add(name);
			}
			if ((marks & NEWS) != 0) {
				news.add(name);
			}
		}
		return new RecipesPayload(isLimited, isWhole, names, unseen, news);
	}
}
