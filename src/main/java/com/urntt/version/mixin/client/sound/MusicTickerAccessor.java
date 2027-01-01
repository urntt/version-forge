package com.urntt.version.mixin.client.sound;

import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MusicTicker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Gives access to the song that vanilla plays and to its break. */
@Mixin(MusicTicker.class)
public interface MusicTickerAccessor {
	@Accessor("currentMusic")
	ISound version$playing();

	@Accessor("timeUntilNextMusic")
	void version$setDelay(int ticks);
}
