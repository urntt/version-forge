package com.urntt.version.client.sound;

import com.urntt.version.mixin.client.sound.PlayingSoundsAccessor;
import com.urntt.version.mixin.client.sound.SoundManagerAccessor;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;

/**
 * Tells when a song is over. The engine begins songs in a thread of its own, which can take longer than a tick. 1.8.9 takes
 * such a song for over, forgets it, and later plays another one at the same time.
 */
public final class PlayingSongs {
	private PlayingSongs() {
	}

	public static boolean isPlaying(final SoundHandler sounds, final ISound song) {
		return sounds.isSoundPlaying(song) || isStarting(((SoundManagerAccessor) sounds).version$sounds(), song);
	}

	/** 1.8.9 itself keeps every sound for a second, whether the engine plays it or not. */
	private static boolean isStarting(final SoundManager manager, final ISound song) {
		PlayingSoundsAccessor sounds = (PlayingSoundsAccessor) manager;
		Integer keptUntil = sounds.version$keptUntil().get(sounds.version$names().get(song));
		return sounds.version$isLoaded() && keptUntil != null && keptUntil > sounds.version$time();
	}
}
