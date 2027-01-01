package com.urntt.version.mixin.client.sound;

import java.util.Map;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reaches the sounds that play, and those that wait to. */
@Mixin(SoundManager.class)
public interface PlayingSoundsAccessor {
	@Accessor("playingSounds")
	Map<String, ISound> version$playing();

	/** Whether the sounds have started. */
	@Accessor("loaded")
	boolean version$isLoaded();

	@Accessor("delayedSounds")
	Map<ISound, Integer> version$delayed();

	@Accessor("invPlayingSounds")
	Map<ISound, String> version$names();

	/** Until when each sound is kept in any case, by its name. */
	@Accessor("playingSoundsStopTime")
	Map<String, Integer> version$keptUntil();

	/** How many ticks the sounds have run. */
	@Accessor("playTime")
	int version$time();
}
