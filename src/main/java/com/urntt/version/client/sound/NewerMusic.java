package com.urntt.version.client.sound;

import com.urntt.version.VersionRules;
import com.urntt.version.client.assets.NewerSongs;
import com.urntt.version.client.assets.Song;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.client.sound.MusicTickerAccessor;
import com.urntt.version.mixin.client.sound.SoundPoolAccessor;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MusicTicker;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.audio.SoundEventAccessorComposite;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * {@link Features#MUSIC}: plays the newer release's background music when that release would. Where a song is not there and
 * cannot be had, and where the player's resource pack has songs of its own, 1.8.9's play at these times.
 */
public final class NewerMusic {
	private static final int FIRST_DELAY = 100;

	private final Minecraft minecraft = Minecraft.getMinecraft();
	private final NewerSongs songs;
	private final Random random = new Random();
	private boolean wasOn;
	private int frequency = NewerOption.MUSIC_FREQUENCY.value();
	/** The song that plays, or {@code null}, and what kind of music it is. */
	private ISound playing;
	private BackgroundMusic kind;
	private int delay = FIRST_DELAY;
	/** The song that is being downloaded, or {@code null}, and what kind of music it is. */
	private CompletableFuture<Optional<Song>> search;
	private BackgroundMusic searched;

	public NewerMusic(final NewerSongs songs) {
		this.songs = songs;
	}

	/** Whether this chooses the music, and not 1.8.9. */
	public boolean isOn() {
		return VersionRules.client(Features.MUSIC) == GameVersion.V26_4_1;
	}

	/** The song that plays, or {@code null}. */
	public ISound playing() {
		return this.playing;
	}

	/** Whether {@code sound} goes on while the game is paused. */
	public boolean playsInPause(final ISound sound) {
		return this.isOn() && sound == this.playing;
	}

	@SubscribeEvent
	public void onClientTick(final TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}
		boolean isOn = this.isOn();
		if (isOn != this.wasOn) {
			this.wasOn = isOn;
			this.stop();
			this.minecraft.getMusicTicker().func_181557_a();
			this.delay = FIRST_DELAY;
		}
		if (this.frequency != NewerOption.MUSIC_FREQUENCY.value()) {
			this.frequency = NewerOption.MUSIC_FREQUENCY.value();
			this.chooseDelay();
		}
		if (isOn) {
			this.tick(BackgroundMusic.current(this.minecraft));
		}
	}

	/** The break that goes on is another one, too, after a change of the option. */
	private void chooseDelay() {
		if (this.isOn()) {
			BackgroundMusic wanted = BackgroundMusic.current(this.minecraft);
			this.delay = MusicFrequency.delay(this.random, wanted.shortestDelay(), wanted.longestDelay());
		} else {
			MusicTicker.MusicType wanted = this.minecraft.getAmbientMusicType();
			((MusicTickerAccessor) this.minecraft.getMusicTicker())
					.version$setDelay(MusicFrequency.delay(this.random, wanted.getMinDelay(), wanted.getMaxDelay()));
		}
	}

	private void stop() {
		if (this.playing != null) {
			this.minecraft.getSoundHandler().stopSound(this.playing);
			this.playing = null;
		}
	}

	private void tick(final BackgroundMusic wanted) {
		if (this.playing != null) {
			if (wanted.replaces() && !wanted.event().equals(this.kind.event())) {
				// The engine never ends a song that is stopped before it has read any of it.
				this.stop();
				this.delay = Math.min(this.random.nextInt(wanted.shortestDelay() / 2 + 1),
						MusicFrequency.delay(this.random, wanted.shortestDelay(), wanted.longestDelay()));
			} else if (!PlayingSongs.isPlaying(this.minecraft.getSoundHandler(), this.playing)) {
				this.playing = null;
				this.delay = Math.min(this.delay, MusicFrequency.delay(this.random, wanted.shortestDelay(), wanted.longestDelay()));
			}
		}
		this.delay = Math.min(this.delay, wanted.longestDelay());
		if (this.playing == null && !(this.minecraft.currentScreen instanceof GuiDownloadTerrain) && --this.delay <= 0) {
			this.start(wanted);
		}
	}

	/** Plays a song of {@code wanted}, which can take some more ticks until it is there. */
	private void start(final BackgroundMusic wanted) {
		this.delay = 0;
		if (this.isSilent()) {
			return;
		}
		if (this.isFromPack(wanted.older())) {
			this.play(wanted, PositionedSoundRecord.create(wanted.older()));
			return;
		}
		if (this.search == null) {
			this.search = this.songs.next(wanted.event());
			this.searched = wanted;
		}
		if (this.search.isDone()) {
			Optional<Song> song = this.search.isCompletedExceptionally() ? Optional.empty() : this.search.join();
			this.search = null;
			if (this.searched.event().equals(wanted.event())) {
				this.play(wanted, song.isPresent() ? new SongSound(wanted.older(), song.get()) : PositionedSoundRecord.create(wanted.older()));
			}
		}
	}

	private void play(final BackgroundMusic wanted, final ISound song) {
		this.playing = song;
		this.kind = wanted;
		this.delay = Integer.MAX_VALUE;
		this.minecraft.getSoundHandler().playSound(song);
	}

	/** Without the player hearing anything, nothing has to be downloaded. */
	private boolean isSilent() {
		return this.minecraft.gameSettings.getSoundLevel(SoundCategory.MASTER) <= 0.0F
				|| this.minecraft.gameSettings.getSoundLevel(SoundCategory.MUSIC) <= 0.0F;
	}

	private boolean isFromPack(final ResourceLocation event) {
		SoundEventAccessorComposite sounds = this.minecraft.getSoundHandler().getSound(event);
		return sounds != null && ((SoundPoolAccessor) sounds).version$pool().stream()
				.anyMatch(sound -> SoundReplacements.isFromPack(this.minecraft, sound.cloneEntry().getSoundPoolEntryLocation()));
	}
}
