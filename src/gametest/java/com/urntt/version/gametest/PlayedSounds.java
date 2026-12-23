package com.urntt.version.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.audio.ISound;

/** The mod's sounds that the client was asked to play, which also works without a sound device. */
public final class PlayedSounds {
	private static final String DOMAIN = "version";
	private static final List<ISound> PLAYED = new ArrayList<>();

	private PlayedSounds() {
	}

	/** Called by the mixin on the client thread. */
	public static void record(final ISound sound) {
		if (sound.getSoundLocation().getResourceDomain().equals(DOMAIN)) {
			PLAYED.add(sound);
		}
	}

	/** Returns the sounds since the last call, in order. */
	static List<ISound> take(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			List<ISound> played = new ArrayList<>(PLAYED);
			PLAYED.clear();
			return played;
		});
	}

	/** Returns the names of the sounds since the last call, in order and without what they all start with. */
	static String takeNames(final ClientGameTestContext context, final String prefix) {
		List<String> names = new ArrayList<>();
		for (ISound sound : take(context)) {
			String name = sound.getSoundLocation().getResourcePath();
			names.add(name.startsWith(prefix) ? name.substring(prefix.length()) : name);
		}
		return String.join(" ", names);
	}
}
