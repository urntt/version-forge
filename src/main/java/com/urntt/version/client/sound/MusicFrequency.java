package com.urntt.version.client.sound;

import com.urntt.version.client.option.NewerOption;
import java.util.Random;
import net.minecraft.util.MathHelper;

/** How long the breaks between songs are at most, as in 26.4.1 ({@code MusicManager.MusicFrequency}). */
public final class MusicFrequency {
	private static final int FREQUENT = 1;
	private static final int CONSTANT = 2;
	private static final int TEN_MINUTES = 12000;
	private static final int CONSTANT_DELAY = 100;

	private MusicFrequency() {
	}

	/** The ticks until the next song, where they are between {@code shortest} and {@code longest} for this kind of music. */
	public static int delay(final Random random, final int shortest, final int longest) {
		switch (NewerOption.MUSIC_FREQUENCY.value()) {
			case FREQUENT:
				return MathHelper.getRandomIntegerInRange(random, Math.min(shortest, TEN_MINUTES), Math.min(longest, TEN_MINUTES));
			case CONSTANT:
				return CONSTANT_DELAY;
			default:
				return MathHelper.getRandomIntegerInRange(random, shortest, longest);
		}
	}
}
