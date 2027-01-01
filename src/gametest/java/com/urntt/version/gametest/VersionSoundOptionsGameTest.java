package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.assets.NewerAssetsAccess;
import com.urntt.version.client.hud.SongToast;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.sound.NewerMusic;
import com.urntt.version.client.sound.NewerMusicAccess;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.DrawnTexts.DrawnText;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MusicTicker;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.client.audio.SoundPoolEntry;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import paulscode.sound.Source;

/** The options for the sounds of the interface and for the background music. */
final class VersionSoundOptionsGameTest implements ClientGameTest {
	private static final Logger LOGGER = LogManager.getLogger("version-gametest");
	private static final double PRECISION = 1.0E-4;
	private static final int FREQUENT = 1;
	private static final int CONSTANT = 2;
	private static final int NEVER = 0;
	private static final int IN_PAUSE_MENU = 1;
	private static final int ALSO_WHILE_PLAYING = 2;
	private static final int TEN_MINUTES = 12000;

	@Override
	public void run(final ClientGameTestContext context) {
		context.waitFor("the sound engine", client -> (boolean) Internals.get(HeardSounds.engine(), SoundManager.class, "loaded"));
		context.runOnClient(client -> {
			client.gameSettings.setSoundLevel(SoundCategory.MUSIC, 0.5F);
			NewerAssetsAccess.allowDownloads(false);
		});
		try {
			checkMessage();
			checkVolume(context);
			context.createWorld();
			for (GameVersion version : Features.MUSIC.versions()) {
				Settings.choose(context, Features.MUSIC, version);
				checkSlowStart(context, version == GameVersion.V26_4_1);
				checkFrequency(context, version == GameVersion.V26_4_1);
				checkToast(context, version == GameVersion.V26_4_1);
			}
			context.leaveWorld();
			checkMenu(context);
		} finally {
			Settings.configure(context, config -> {
				for (NewerOption option : NewerOption.values()) {
					config.setOption(option, option.defaultValue());
				}
			});
			Settings.choose(context, Features.MUSIC, GameVersion.VANILLA);
		}
	}

	private static void set(final ClientGameTestContext context, final NewerOption option, final int value) {
		Settings.configure(context, config -> config.setOption(option, value));
	}

	// The interface

	/** How loud the engine plays {@code event}, compared with its usual volume. */
	private static double volume(final Minecraft client, final String event) {
		ISound sound = PositionedSoundRecord.create(new ResourceLocation(event), 1.0F);
		SoundPoolEntry entry = new SoundPoolEntry(new ResourceLocation("sounds/random/click.ogg"), 1.0, 1.0, false);
		Method volume = Internals.method(SoundManager.class, "getNormalizedVolume", ISound.class, SoundPoolEntry.class, SoundCategory.class);
		return (float) Internals.call(volume, HeardSounds.engine(), sound, entry, SoundCategory.MASTER) / client.gameSettings.getSoundLevel(SoundCategory.MASTER);
	}

	private static void checkVolume(final ClientGameTestContext context) {
		double usual = context.computeOnClient(client -> volume(client, "random.click"));
		check(usual > 0.1, "a click should be heard, but its volume is " + usual);
		for (int percent : new int[] {100, 40, 0}) {
			set(context, NewerOption.INTERFACE_VOLUME, percent);
			double[] found = context.computeOnClient(client -> new double[] {volume(client, "gui.button.press"), volume(client, "version:ui.toast.in"),
					volume(client, "random.click")});
			LOGGER.info("At {} %, buttons, messages, and a lever have the volume {}", percent, Arrays.toString(found));
			double expected = usual * percent / 100.0;
			check(Math.abs(found[0] - expected) < PRECISION && Math.abs(found[1] - expected) < PRECISION && Math.abs(found[2] - usual) < PRECISION,
					"only buttons and messages should change to " + expected + " at " + percent + " %, but the volumes were " + Arrays.toString(found));
		}
		set(context, NewerOption.INTERFACE_VOLUME, 100);
	}

	// The breaks

	private static NewerMusic newerMusic() {
		return ClientProxy.newerMusic();
	}

	private static ISound playing(final Minecraft client, final boolean isNewer) {
		return isNewer ? newerMusic().playing() : (ISound) Internals.get(client.getMusicTicker(), MusicTicker.class, "currentMusic");
	}

	private static int delay(final ClientGameTestContext context, final boolean isNewer) {
		return context.computeOnClient(client -> isNewer ? (int) Internals.get(newerMusic(), NewerMusic.class, "delay")
				: (int) Internals.get(client.getMusicTicker(), MusicTicker.class, "timeUntilNextMusic"));
	}

	private static void endBreak(final Minecraft client, final boolean isNewer) {
		if (isNewer) {
			Internals.set(newerMusic(), NewerMusic.class, "delay", 1);
		} else {
			Internals.set(client.getMusicTicker(), MusicTicker.class, "timeUntilNextMusic", 1);
		}
	}

	private static ISound waitForSong(final ClientGameTestContext context, final boolean isNewer) {
		context.runOnClient(client -> endBreak(client, isNewer));
		context.waitFor("the music", client -> playing(client, isNewer) != null);
		ISound song = context.computeOnClient(client -> playing(client, isNewer));
		// The engine never ends a song that is stopped before it has read any of it.
		context.waitFor("the engine to play " + song.getSoundLocation(), client -> {
			Source source = HeardSounds.source(song);
			return source != null && source.playing();
		});
		return song;
	}

	private static void endSong(final ClientGameTestContext context, final boolean isNewer) {
		context.waitFor("the break after the song", client -> {
			ISound song = playing(client, isNewer);
			if (song != null) {
				client.getSoundHandler().stopSound(song);
			}
			return song == null;
		});
	}

	/** The engine begins a song in its own thread. If that takes longer than a tick, the song is not over yet. */
	private static void checkSlowStart(final ClientGameTestContext context, final boolean isNewer) {
		// Music of a test before this one can still play.
		endSong(context, isNewer);
		ISound song = waitForSong(context, isNewer);
		context.runOnClient(client -> HeardSounds.holdStart(song));
		context.waitFor("silence", client -> !HeardSounds.source(song).playing());
		context.waitTicks(3);
		check(context.computeOnClient(client -> playing(client, isNewer)) == song, "a song that the engine has yet to begin should not be taken for over");
		context.waitFor("the end of the song", client -> playing(client, isNewer) != song);
	}

	/** The breaks after a song and after a change of the option. */
	private static void checkFrequency(final ClientGameTestContext context, final boolean isNewer) {
		int[] usual = context.computeOnClient(client -> isNewer
				? Arrays.stream(NewerMusicAccess.current().split(" ")).skip(1).mapToInt(Integer::parseInt).toArray()
				: new int[] {client.getAmbientMusicType().getMinDelay(), client.getAmbientMusicType().getMaxDelay()});
		int[][] expected = {usual, {Math.min(usual[0], TEN_MINUTES), Math.min(usual[1], TEN_MINUTES)}, {100, 100}};
		for (int frequency : new int[] {CONSTANT, FREQUENT, 0}) {
			set(context, NewerOption.MUSIC_FREQUENCY, frequency);
			context.waitTicks(2);
			int changed = delay(context, isNewer);
			waitForSong(context, isNewer);
			endSong(context, isNewer);
			int after = delay(context, isNewer);
			String what = "the breaks of " + (isNewer ? "the newer" : "1.8.9's") + " music with the option " + frequency;
			LOGGER.info("{}: {} after a change, {} after a song, of {}", what, changed, after, Arrays.toString(expected[frequency]));
			for (int delay : new int[] {changed, after}) {
				// Some ticks have gone by.
				check(delay > expected[frequency][0] - 20 && delay <= expected[frequency][1], what + " should be " + Arrays.toString(expected[frequency])
						+ ", but were " + changed + " after a change, and " + after + " after a song");
			}
		}
	}

	// The message

	private static float visiblePart(final long time) {
		return (float) Internals.call(Internals.method(SongToast.class, "visiblePart", long.class), null, time);
	}

	private static void checkMessage() {
		String found = "";
		for (long time : new long[] {0L, 300L, 600L, 5599L, 5900L, 6200L, 60000L}) {
			found += String.format("%.2f ", visiblePart(time));
		}
		LOGGER.info("The message is so far on the screen: {}", found);
		check(found.equals("0.00 0.25 1.00 1.00 0.75 0.00 0.00 "), "the message should come and go, but is so far on the screen: " + found);
		String colors = "";
		for (long time : new long[] {0L, 375L, 750L, 1500L, 9000L}) {
			colors += String.format("%06x ", (int) Internals.call(Internals.method(SongToast.class, "notesColor", long.class), null, time));
		}
		LOGGER.info("The colors of the notes: {}", colors);
		check(colors.equals("e6e6e6 d5d5d1 c4c4bc 48dfff e6e6e6 "), "the notes should change their color step by step, but had " + colors);
	}

	/** What the message says at the end of a frame. */
	private static List<DrawnText> message() {
		return DrawnTexts.of(() -> ClientProxy.songToast().onFrame(new TickEvent.RenderTickEvent(TickEvent.Phase.END, 1.0F)));
	}

	private static String message(final ClientGameTestContext context) {
		return context.computeOnClient(client -> message().stream().map(text -> text.text).collect(Collectors.joining(", ")));
	}

	/** What the pause menu says besides its own texts. */
	private static String menuMessage(final ClientGameTestContext context, final int option) {
		set(context, NewerOption.MUSIC_TOAST, NEVER);
		List<String> own = context.computeOnClient(VersionSoundOptionsGameTest::menuTexts);
		set(context, NewerOption.MUSIC_TOAST, option);
		List<String> texts = new ArrayList<>(context.computeOnClient(VersionSoundOptionsGameTest::menuTexts));
		own.forEach(texts::remove);
		return String.join(", ", texts);
	}

	private static List<String> menuTexts(final Minecraft client) {
		return DrawnTexts.of(() -> ForgeHooksClient.drawScreen(client.currentScreen, 0, 0, 1.0F)).stream().map(text -> text.text)
				.collect(Collectors.toList());
	}

	private static String name(final Minecraft client, final ISound song) {
		SoundPoolEntry entry = (SoundPoolEntry) ((Map<?, ?>) Internals.get(HeardSounds.engine(), SoundManager.class, "playingSoundPoolEntries"))
				.get(song);
		return ClientProxy.newerAssets().songNames().of(entry.getSoundPoolEntryLocation().getResourcePath());
	}

	private static void checkToast(final ClientGameTestContext context, final boolean isNewer) {
		ISound song = waitForSong(context, isNewer);
		String kind = isNewer ? "the newer music" : "1.8.9's music";
		check(message(context).isEmpty(), "without the option, no message should come");
		set(context, NewerOption.MUSIC_TOAST, IN_PAUSE_MENU);
		// If the names with their composers are there, the mod reads them now.
		context.waitTicks(40);
		String name = context.computeOnClient(client -> name(client, song));
		LOGGER.info("The song of {} is {}", kind, name);
		check(name.length() > 2 && !name.contains(".") && !name.contains("_"), "the song should have a name, but it was " + name);
		check(message(context).isEmpty(), "with the option for the pause menu, no message should come in the game");
		set(context, NewerOption.MUSIC_TOAST, ALSO_WHILE_PLAYING);
		context.waitTicks(20);
		String shown = message(context);
		check(shown.equals(name), "the message about " + kind + " should be " + name + ", was " + shown);
		if (isNewer) {
			context.tryTakeScreenshot("version-song");
		}
		context.runOnClient(client -> client.gameSettings.hideGUI = true);
		check(message(context).isEmpty(), "the message should be hidden with the rest of the interface");
		context.runOnClient(client -> client.gameSettings.hideGUI = false);

		context.runOnClient(Minecraft::displayInGameMenu);
		context.waitFor("the pause menu", client -> client.currentScreen instanceof GuiIngameMenu);
		check(message(context).isEmpty(), "the message should only be there once in the pause menu");
		for (int option : new int[] {IN_PAUSE_MENU, ALSO_WHILE_PLAYING, NEVER}) {
			String expected = option == NEVER ? "" : name;
			String found = menuMessage(context, option);
			check(found.equals(expected), "the pause menu should show \"" + expected + "\" with the option " + option + ", but shows \"" + found + "\"");
		}
		set(context, NewerOption.MUSIC_TOAST, ALSO_WHILE_PLAYING);
		if (isNewer) {
			context.tryTakeScreenshot("version-song-paused");
		}
		context.runOnClient(client -> client.gameSettings.setSoundLevel(SoundCategory.MUSIC, 0.0F));
		check(menuMessage(context, IN_PAUSE_MENU).isEmpty(), "nobody hears music without a volume, so the menu should not tell of it");
		context.setScreen(() -> null);
		context.runOnClient(client -> client.gameSettings.setSoundLevel(SoundCategory.MUSIC, 0.5F));

		// The message is gone after some seconds, and comes back with the next song.
		set(context, NewerOption.MUSIC_TOAST, ALSO_WHILE_PLAYING);
		// The song ended when it became silent, which the game notices a tick later.
		endSong(context, isNewer);
		waitForSong(context, isNewer);
		context.waitTicks(140);
		check(message(context).isEmpty(), "the message should be gone after 7 seconds, but it says " + message(context));
		endSong(context, isNewer);
		ISound next = waitForSong(context, isNewer);
		context.waitFor("the next message", client -> message().stream().anyMatch(text -> text.text.equals(name(client, next))));
		set(context, NewerOption.MUSIC_TOAST, NEVER);
		endSong(context, isNewer);
	}

	/** Also outside of worlds, on top of the screen. */
	private static void checkMenu(final ClientGameTestContext context) {
		context.waitFor("the title screen", client -> client.currentScreen instanceof GuiMainMenu);
		set(context, NewerOption.MUSIC_TOAST, ALSO_WHILE_PLAYING);
		Settings.choose(context, Features.MUSIC, GameVersion.V1_8_9);
		ISound song = waitForSong(context, false);
		context.waitFor("the message", client -> message().stream().anyMatch(text -> text.text.equals(name(client, song))));
		context.waitTicks(15);
		context.tryTakeScreenshot("version-song-title-screen");
	}
}
