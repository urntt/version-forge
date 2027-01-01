package com.urntt.version.client.sound;

import com.urntt.version.client.assets.Song;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSound;
import net.minecraft.client.audio.SoundPoolEntry;
import net.minecraft.util.ResourceLocation;

/** A song of the newer release, which the game takes for its own music of that kind. */
final class SongSound extends PositionedSound {
	private final Song song;

	SongSound(final ResourceLocation older, final Song song) {
		super(older);
		this.song = song;
		this.attenuationType = ISound.AttenuationType.NONE;
	}

	/** What the game plays, instead of one of its own songs. */
	SoundPoolEntry entry() {
		return new SoundPoolEntry(this.song.location(), 1.0, this.song.volume(), true);
	}
}
