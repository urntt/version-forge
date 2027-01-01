package com.urntt.version.gametest.mixin;

import com.urntt.version.gametest.HeardSounds;
import java.util.Map;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.client.audio.SoundPoolEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records what the sound engine gets to play. */
@Mixin(SoundManager.class)
public abstract class SoundManagerMixin {
	@Shadow
	private Map<ISound, SoundPoolEntry> playingSoundPoolEntries;

	@Inject(method = "playSound", at = @At("RETURN"))
	private void version$recordHeard(final ISound sound, final CallbackInfo info) {
		SoundPoolEntry entry = this.playingSoundPoolEntries.get(sound);
		if (entry != null) {
			HeardSounds.record(sound, entry);
		}
	}
}
