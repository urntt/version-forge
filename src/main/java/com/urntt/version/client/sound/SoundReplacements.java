package com.urntt.version.client.sound;

import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundEventAccessorComposite;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundPoolEntry;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Plays the newer release's sounds instead of 1.8.9's, for {@link Features#SOUNDS} and {@link Features#BLOCK_SOUNDS}. The game
 * goes on with 1.8.9's sound, by which it and other mods know it, but takes a file of the newer one. Where the newer files are
 * not there, or the player's resource pack has another file for 1.8.9's sound, everything stays as it is.
 */
public final class SoundReplacements {
	private static final String VANILLA = "minecraft";
	/** How far a sound is heard that is not louder than usual, unless the newer release says otherwise. */
	private static final int RANGE = 16;
	/** The effect of a block that breaks, with particles and a sound. */
	private static final int BREAK_EFFECT = 2001;

	private final Minecraft minecraft = Minecraft.getMinecraft();
	private final WorldSounds worldSounds = new WorldSounds();
	private final BlockSounds blockSounds = new BlockSounds();
	/** The block that breaks right now, or {@code null}. */
	private IBlockState breaking;
	/** How far the sound that is about to play is heard, or 0 for as far as 1.8.9's. */
	private float range;

	private static boolean isOn(final Feature feature) {
		return VersionRules.client(feature) == GameVersion.V26_4_1;
	}

	/** The game begins an effect with a sound. */
	public void onEffect(final int type, final int data) {
		this.breaking = type == BREAK_EFFECT ? Block.getStateById(data) : null;
	}

	public void onEffectEnd() {
		this.breaking = null;
	}

	/**
	 * Whether {@code sound} should wait for a tick: it can be that of a block another player places, of which the server only
	 * tells after the sound.
	 */
	public boolean shouldWait(final ISound sound) {
		if (this.breaking != null || !isOn(Features.BLOCK_SOUNDS) || !this.isInWorld(sound)) {
			return false;
		}
		PlayedSound played = played(sound);
		return this.blockSounds.canBePlacing(played)
				&& !this.blockSounds.isThere(played, new SoundPlace(this.minecraft.theWorld, sound).block());
	}

	/** Whether {@code sound} is one of 1.8.9's at a place in the world, and not one of the interface. */
	private boolean isInWorld(final ISound sound) {
		return this.minecraft.theWorld != null && sound.getAttenuationType() != ISound.AttenuationType.NONE
				&& sound.getSoundLocation().getResourceDomain().equals(VANILLA);
	}

	private static PlayedSound played(final ISound sound) {
		return PlayedSound.older(sound.getSoundLocation().getResourcePath(), sound.getVolume(), sound.getPitch());
	}

	/** What to play instead of {@code vanilla}, which the game has chosen for {@code sound}. */
	public SoundPoolEntry entry(final ISound sound, final SoundPoolEntry vanilla) {
		this.range = 0.0F;
		if (sound instanceof SongSound) {
			return ((SongSound) sound).entry();
		}
		if (sound.getSoundLocation().getResourceDomain().equals(VersionMod.MOD_ID) && sound.getAttenuationType() != ISound.AttenuationType.NONE) {
			this.range = range(PlayedSound.newer(sound.getSoundLocation().getResourcePath(), sound.getVolume(), sound.getPitch()), vanilla);
			return vanilla;
		}
		if (sound.getVolume() <= 0.0F || !this.isInWorld(sound) || isFromPack(this.minecraft, vanilla.getSoundPoolEntryLocation())) {
			return vanilla;
		}
		PlayedSound newer = this.newer(sound);
		if (newer == null) {
			return vanilla;
		}
		if (newer == PlayedSound.SILENCE) {
			return new SoundPoolEntry(vanilla.getSoundPoolEntryLocation(), vanilla.getPitch(), 0.0, vanilla.isStreamingSound());
		}
		SoundPoolEntry entry = newer.event().equals(sound.getSoundLocation()) ? vanilla : this.event(newer).cloneEntry();
		this.range = range(newer, entry);
		return new SoundPoolEntry(entry.getSoundPoolEntryLocation(), entry.getPitch() * newer.pitch() / sound.getPitch(),
				entry.getVolume() * newer.volume() / sound.getVolume(), entry.isStreamingSound());
	}

	private static float range(final PlayedSound sound, final SoundPoolEntry entry) {
		return Math.max(sound.volume() * (float) entry.getVolume(), 1.0F) * range(sound.event());
	}

	/** How far the sounds of {@code event} are heard that are not louder than usual. */
	static int range(final ResourceLocation event) {
		return event.getResourceDomain().equals(VersionMod.MOD_ID) ? ClientProxy.newerAssets().range(event.getResourcePath()) : RANGE;
	}

	/** How far to hear the sound for which {@link #entry} has just chosen a file, instead of {@code vanilla}. */
	public float range(final float vanilla) {
		return this.range == 0.0F ? vanilla : this.range;
	}

	/** What the newer release plays instead of {@code sound}, or {@code null} if the same or if its files are not there. */
	private PlayedSound newer(final ISound sound) {
		SoundPlace place = new SoundPlace(this.minecraft.theWorld, sound);
		PlayedSound played = played(sound);
		PlayedSound newer = null;
		if (isOn(Features.BLOCK_SOUNDS)) {
			newer = this.present(this.breaking == null ? this.blockSounds.newer(played, place) : this.blockSounds.broken(played, this.breaking));
		}
		PlayedSound chosen = newer == null ? played : newer;
		if (isOn(Features.SOUNDS) && chosen.event().getResourceDomain().equals(VANILLA)) {
			PlayedSound world = this.present(this.worldSounds.newer(chosen, place));
			newer = world == null ? newer : world;
		}
		return newer;
	}

	private PlayedSound present(final PlayedSound sound) {
		return sound == null || sound == PlayedSound.SILENCE || this.event(sound) != null ? sound : null;
	}

	/** The sounds of the event of {@code sound}, or {@code null} if they are not there. */
	private SoundEventAccessorComposite event(final PlayedSound sound) {
		SoundEventAccessorComposite event = this.minecraft.getSoundHandler().getSound(sound.event());
		return event == null || event.cloneEntry() == SoundHandler.missing_sound ? null : event;
	}

	/** Whether the player's or the server's resource packs have {@code file}. */
	static boolean isFromPack(final Minecraft minecraft, final ResourceLocation file) {
		ResourcePackRepository packs = minecraft.getResourcePackRepository();
		for (ResourcePackRepository.Entry entry : packs.getRepositoryEntries()) {
			if (entry.getResourcePack().resourceExists(file)) {
				return true;
			}
		}
		IResourcePack server = packs.getResourcePackInstance();
		return server != null && server.resourceExists(file);
	}

	/** 1.8.9's code asks for some sounds that it does not have, and plays nothing. */
	@SubscribeEvent
	public void onPlay(final PlaySoundEvent event) {
		ISound sound = event.result;
		if (event.category != null || sound == null || !isOn(Features.SOUNDS) || !this.isInWorld(sound)
				|| this.minecraft.getSoundHandler().getSound(sound.getSoundLocation()) != null) {
			return;
		}
		PlayedSound newer = this.present(this.worldSounds.newer(played(sound), new SoundPlace(this.minecraft.theWorld, sound)));
		if (newer != null) {
			event.result = new PositionedSoundRecord(newer.event(), newer.volume(), newer.pitch(), sound.getXPosF(), sound.getYPosF(),
					sound.getZPosF());
			ClientProxy.subtitles().onSound(event.result);
		}
	}
}
