package com.urntt.version.client.sound;

import net.minecraft.client.Minecraft;

/** Lets the game tests see which music the mod would choose. */
public final class NewerMusicAccess {
	private NewerMusicAccess() {
	}

	/** The newer release's name of the music for where the player is, with the ticks that its breaks take at least and at most. */
	public static String current() {
		BackgroundMusic music = BackgroundMusic.current(Minecraft.getMinecraft());
		return music.event() + " " + music.shortestDelay() + " " + music.longestDelay();
	}
}
