package com.urntt.version.mixin.client.sound;

import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reaches what plays the sounds. */
@Mixin(SoundHandler.class)
public interface SoundManagerAccessor {
	@Accessor("sndManager")
	SoundManager version$sounds();
}
