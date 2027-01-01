package com.urntt.version.client.assets;

import com.urntt.version.VersionMod;
import net.minecraft.util.ResourceLocation;

/** One of the newer release's songs. */
public final class Song {
	private final NewerFile file;
	private final float volume;
	private final int weight;

	Song(final NewerFile file, final float volume, final int weight) {
		this.file = file;
		this.volume = volume;
		this.weight = weight;
	}

	NewerFile file() {
		return this.file;
	}

	/** Where the game finds the song once it is there. */
	public ResourceLocation location() {
		return new ResourceLocation(VersionMod.MOD_ID, this.file.path());
	}

	/** How loud the newer release plays it, as some recordings are louder than others. */
	public float volume() {
		return this.volume;
	}

	/** How much more often it plays than others. */
	int weight() {
		return this.weight;
	}
}
