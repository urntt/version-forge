package com.urntt.version.network;

import com.urntt.version.advancement.Shown;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;

/** Tells a client what is new about the player's advancements. */
public final class AdvancementsPayload {
	/** The channel's name; 1.8.9 allows 20 characters. */
	public static final String CHANNEL = "version:advancements";

	/** Tells that there are none any more. */
	public static final AdvancementsPayload NONE = new AdvancementsPayload(false, true, Collections.emptyList(), Collections.emptyList(), false);

	private final boolean isOn;
	private final boolean isWhole;
	private final List<Shown> shown;
	private final List<ResourceLocation> gone;
	private final boolean isNews;

	/**
	 * @param isOn whether the server has advancements
	 * @param isWhole whether the client has to forget what it knew
	 * @param shown those that are new or changed
	 * @param gone those that the player does not see any more
	 * @param isNews whether the player is to see a message about those that are done
	 */
	public AdvancementsPayload(final boolean isOn, final boolean isWhole, final List<Shown> shown, final List<ResourceLocation> gone,
			final boolean isNews) {
		this.isOn = isOn;
		this.isWhole = isWhole;
		this.shown = Collections.unmodifiableList(new ArrayList<>(shown));
		this.gone = Collections.unmodifiableList(new ArrayList<>(gone));
		this.isNews = isNews;
	}

	public boolean isOn() {
		return this.isOn;
	}

	public boolean isWhole() {
		return this.isWhole;
	}

	public List<Shown> shown() {
		return this.shown;
	}

	public List<ResourceLocation> gone() {
		return this.gone;
	}

	public boolean isNews() {
		return this.isNews;
	}

	void write(final PacketBuffer buffer) {
		buffer.writeBoolean(this.isOn);
		buffer.writeBoolean(this.isWhole);
		buffer.writeBoolean(this.isNews);
		buffer.writeVarIntToBuffer(this.shown.size());
		this.shown.forEach(shown -> shown.write(buffer));
		buffer.writeVarIntToBuffer(this.gone.size());
		this.gone.forEach(id -> buffer.writeString(id.toString()));
	}

	/**
	 * Reads what {@link #write} wrote.
	 *
	 * @throws RuntimeException if the payload is malformed
	 */
	public static AdvancementsPayload read(final PacketBuffer buffer) {
		boolean isOn = buffer.readBoolean();
		boolean isWhole = buffer.readBoolean();
		boolean isNews = buffer.readBoolean();
		List<Shown> shown = new ArrayList<>();
		for (int left = buffer.readVarIntFromBuffer(); left > 0; left--) {
			shown.add(Shown.read(buffer));
		}
		List<ResourceLocation> gone = new ArrayList<>();
		for (int left = buffer.readVarIntFromBuffer(); left > 0; left--) {
			gone.add(new ResourceLocation(buffer.readStringFromBuffer(Short.MAX_VALUE)));
		}
		return new AdvancementsPayload(isOn, isWhole, shown, gone, isNews);
	}
}
