package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.VersionMod;
import com.urntt.version.mixin.client.sound.SoundPoolAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.ISoundEventAccessor;
import net.minecraft.client.audio.SoundEventAccessorComposite;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.client.audio.SoundPoolEntry;
import net.minecraft.util.ResourceLocation;
import paulscode.sound.Library;
import paulscode.sound.Source;
import paulscode.sound.SoundSystem;
import paulscode.sound.SoundSystemConfig;

/** Remembers what the sound engine got to play, for the tests. It does not count what is heard everywhere, such as music and buttons. */
public final class HeardSounds {
	private static final List<Heard> HEARD = new ArrayList<>();
	/** The server sends pitches in bytes. */
	private static final double PRECISION = 0.02;

	private HeardSounds() {
	}

	/** Called by the mixin on the client thread. */
	public static void record(final ISound sound, final SoundPoolEntry entry) {
		if (sound.getAttenuationType() != ISound.AttenuationType.NONE) {
			HEARD.add(new Heard(sound, entry));
		}
	}

	/** Returns what was heard since the last call, in order. */
	static List<Heard> take(final ClientGameTestContext context) {
		return context.computeOnClient(client -> takeNow());
	}

	static List<Heard> takeNow() {
		List<Heard> heard = new ArrayList<>(HEARD);
		HEARD.clear();
		return heard;
	}

	/** The event {@code name}, which is one of the mod's unless it has a namespace. */
	static ResourceLocation event(final String name) {
		return name.contains(":") ? new ResourceLocation(name) : new ResourceLocation(VersionMod.MOD_ID, name);
	}

	/** The sounds from which the event {@code name} chooses. */
	static List<SoundPoolEntry> choices(final String name) {
		SoundEventAccessorComposite event = Minecraft.getMinecraft().getSoundHandler().getSound(event(name));
		check(event != null, "there should be sounds for " + name);
		List<SoundPoolEntry> choices = new ArrayList<>();
		for (ISoundEventAccessor<SoundPoolEntry> choice : ((SoundPoolAccessor) event).version$pool()) {
			choices.add(choice.cloneEntry());
		}
		return choices;
	}

	static SoundManager engine() {
		return (SoundManager) Internals.get(Minecraft.getMinecraft().getSoundHandler(), SoundHandler.class, "sndManager");
	}

	/** What the engine knows of {@code sound}, or {@code null} if it does not play. */
	static Source source(final ISound sound) {
		Map<?, ?> playing = (Map<?, ?>) Internals.get(engine(), SoundManager.class, "playingSounds");
		Library library = (Library) Internals.get(Internals.get(engine(), SoundManager.class, "sndSystem"), SoundSystem.class, "soundLibrary");
		synchronized (SoundSystemConfig.THREAD_SYNC) {
			for (Map.Entry<?, ?> entry : playing.entrySet()) {
				if (entry.getValue() == sound) {
					return library.getSources().get(entry.getKey());
				}
			}
		}
		return null;
	}

	/** Makes {@code sound} as new as at its start, when the engine does not play it yet. */
	@SuppressWarnings("unchecked")
	static void holdStart(final ISound sound) {
		String name = (String) ((Map<?, ?>) Internals.get(engine(), SoundManager.class, "invPlayingSounds")).get(sound);
		Map<String, Integer> keptUntil = (Map<String, Integer>) Internals.get(engine(), SoundManager.class, "playingSoundsStopTime");
		keptUntil.put(name, (int) Internals.get(engine(), SoundManager.class, "playTime") + 20);
		((SoundSystem) Internals.get(engine(), SoundManager.class, "sndSystem")).stop(name);
	}

	/** Something the engine got to play. */
	static final class Heard {
		private final ISound sound;
		private final ResourceLocation file;
		private final double volume;
		private final double pitch;

		private Heard(final ISound sound, final SoundPoolEntry entry) {
			this.sound = sound;
			this.file = entry.getSoundPoolEntryLocation();
			this.volume = sound.getVolume() * entry.getVolume();
			this.pitch = sound.getPitch() * entry.getPitch();
		}

		ISound sound() {
			return this.sound;
		}

		ResourceLocation file() {
			return this.file;
		}

		/** Whether this is one of the sounds of the event {@code name}, with that volume and pitch. */
		boolean is(final String name, final float expectedVolume, final float expectedPitch) {
			for (SoundPoolEntry choice : choices(name)) {
				if (choice.getSoundPoolEntryLocation().equals(this.file) && Math.abs(choice.getVolume() * expectedVolume - this.volume) < PRECISION
						&& Math.abs(choice.getPitch() * expectedPitch - this.pitch) < PRECISION) {
					return true;
				}
			}
			return false;
		}

		@Override
		public String toString() {
			return String.format(Locale.ROOT, "%s (%.3f, %.3f) for %s", this.file, this.volume, this.pitch, this.sound.getSoundLocation());
		}
	}
}
