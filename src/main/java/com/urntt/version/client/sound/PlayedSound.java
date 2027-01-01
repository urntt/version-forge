package com.urntt.version.client.sound;

import com.urntt.version.VersionMod;
import net.minecraft.util.ResourceLocation;

/** A sound event with the volume and the pitch that the game's code asks for, before those of the event's own sounds. */
final class PlayedSound {
	private static final String VANILLA = "minecraft";
	/** Plays nothing. */
	static final PlayedSound SILENCE = new PlayedSound(null, 0.0F, 1.0F);

	private final ResourceLocation event;
	private final float volume;
	private final float pitch;

	private PlayedSound(final ResourceLocation event, final float volume, final float pitch) {
		this.event = event;
		this.volume = volume;
		this.pitch = pitch;
	}

	/** One of 1.8.9's events. */
	static PlayedSound older(final String name, final float volume, final float pitch) {
		return new PlayedSound(new ResourceLocation(VANILLA, name), volume, pitch);
	}

	/** One of the newer release's events, by the name it has there. */
	static PlayedSound newer(final String name, final float volume, final float pitch) {
		return new PlayedSound(new ResourceLocation(VersionMod.MOD_ID, name), volume, pitch);
	}

	/** The newer event {@code name}, asked for in the same way. */
	PlayedSound asNewer(final String name) {
		return newer(name, this.volume, this.pitch);
	}

	/** One of 1.8.9's events, asked for in the same way. */
	PlayedSound asOlder(final String name) {
		return older(name, this.volume, this.pitch);
	}

	PlayedSound times(final float volumeFactor, final float pitchFactor) {
		return new PlayedSound(this.event, this.volume * volumeFactor, this.pitch * pitchFactor);
	}

	ResourceLocation event() {
		return this.event;
	}

	String name() {
		return this.event.getResourcePath();
	}

	float volume() {
		return this.volume;
	}

	float pitch() {
		return this.pitch;
	}
}
