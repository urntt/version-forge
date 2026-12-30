package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.VersionMod;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.util.ResourceLocation;
import paulscode.sound.Library;
import paulscode.sound.SoundBuffer;
import paulscode.sound.SoundSystem;
import paulscode.sound.SoundSystemConfig;
import paulscode.sound.SoundSystemLogger;
import paulscode.sound.codecs.CodecJOrbis;

/**
 * Puts the game's sound engine to the test. Without a sound device, which computers that run tests often lack, it still
 * reads and plays everything, only into nothing. It works in a thread of its own; if that hangs, the game soon does too.
 */
final class SoundEngine {
	private static final long READ_MILLIS = 60_000L;
	/** Playing every event this often picks every one of its sounds sooner or later. */
	private static final int MAX_ROUNDS = 400;

	private SoundEngine() {
	}

	/** Checks that the game can read the mod's sounds at {@code paths} to their ends. */
	static void checkFiles(final Collection<String> paths) {
		List<String> wrong = Collections.synchronizedList(new ArrayList<>());
		String[] current = new String[1];
		int[] samples = new int[1];
		Thread reader = new Thread(() -> {
			for (String path : paths) {
				current[0] = path;
				CodecJOrbis codec = new CodecJOrbis();
				SoundBuffer sound = codec.initialize(url(path)) ? codec.readAll() : null;
				if (sound == null || sound.audioData.length == 0) {
					wrong.add(path);
				} else {
					samples[0] += sound.audioData.length / 2;
				}
			}
		}, "reader of sounds");
		reader.setDaemon(true);
		reader.start();
		try {
			reader.join(READ_MILLIS);
		} catch (InterruptedException e) {
			throw new AssertionError(e);
		}
		check(!reader.isAlive(), "the game should find the end of " + current[0]);
		check(wrong.isEmpty(), "the game should be able to read " + wrong);
		LOGGER.info("The game can read {} sounds with {} samples", paths.size(), samples[0]);
	}

	private static URL url(final String path) {
		try {
			return new URL(null, "test:" + path, new URLStreamHandler() {
				@Override
				protected URLConnection openConnection(final URL url) {
					return new URLConnection(url) {
						@Override
						public void connect() {
						}

						@Override
						public InputStream getInputStream() throws IOException {
							return Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation(VersionMod.MOD_ID, path)).getInputStream();
						}
					};
				}
			});
		} catch (MalformedURLException e) {
			throw new AssertionError(e);
		}
	}

	/**
	 * Plays {@code events} all at once, again and again, until the engine has read the sounds at {@code paths}, all of theirs.
	 * It is asked for the next sound while it reads the last one, as when a player clicks fast.
	 */
	static void checkRush(final ClientGameTestContext context, final Collection<String> events, final Collection<String> paths) {
		// The engine reads a file only once, so it has to forget those it knows.
		context.runOnClient(client -> manager(client).reloadSoundSystem());
		context.waitFor("the sound engine", client -> (boolean) Internals.get(manager(client), SoundManager.class, "loaded"));
		List<String> errors = Collections.synchronizedList(new ArrayList<>());
		SoundSystemLogger logger = SoundSystemConfig.getLogger();
		SoundSystemConfig.setLogger(new SoundSystemLogger() {
			@Override
			public void message(final String message, final int indent) {
				logger.message(message, indent);
			}

			@Override
			public void importantMessage(final String message, final int indent) {
				logger.importantMessage(message, indent);
			}

			@Override
			public void errorMessage(final String place, final String message, final int indent) {
				errors.add(place + ": " + message);
			}
		});
		Set<String> unread = new TreeSet<>();
		paths.forEach(path -> unread.add(VersionMod.MOD_ID + ":" + path));
		int rounds = 0;
		while (!unread.isEmpty() && errors.isEmpty()) {
			check(++rounds <= MAX_ROUNDS, "the sound engine should have read " + unread);
			context.runOnClient(client -> events.forEach(event -> client.getSoundHandler()
					.playSound(PositionedSoundRecord.create(new ResourceLocation(VersionMod.MOD_ID, event)))));
			context.waitTick();
			unread.removeAll(context.computeOnClient(SoundEngine::read));
		}
		SoundSystemConfig.setLogger(logger);
		check(errors.isEmpty(), "the sound engine should read every sound, but says " + errors);
		LOGGER.info("The sound engine has read {} sounds while it played {} events {} times", paths.size(), events.size(), rounds);
	}

	private static SoundManager manager(final Minecraft client) {
		return (SoundManager) Internals.get(client.getSoundHandler(), SoundHandler.class, "sndManager");
	}

	/** The sounds that the engine has read so far. */
	private static List<String> read(final Minecraft client) {
		Library library = (Library) Internals.get(Internals.get(manager(client), SoundManager.class, "sndSystem"), SoundSystem.class, "soundLibrary");
		check(library != null && !library.getClass().equals(Library.class), "the sound engine should work without a sound device, see build.gradle.kts");
		synchronized (SoundSystemConfig.THREAD_SYNC) {
			return new ArrayList<>(library.getAllLoadedFilenames());
		}
	}
}
