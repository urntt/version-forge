package com.urntt.version.mixin.client.sound;

import java.util.List;
import net.minecraft.client.audio.ISoundEventAccessor;
import net.minecraft.client.audio.SoundEventAccessorComposite;
import net.minecraft.client.audio.SoundPoolEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What a sound event chooses from. */
@Mixin(SoundEventAccessorComposite.class)
public interface SoundPoolAccessor {
	@Accessor("soundPool")
	List<ISoundEventAccessor<SoundPoolEntry>> version$pool();
}
