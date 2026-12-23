package com.urntt.version.mixin.client.sound;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.option.NewerOption;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link NewerOption#SUBTITLES}: every sound, also with the volume at zero, for which Forge has no event. */
@Mixin(SoundManager.class)
public abstract class SubtitleMixin {
	@Inject(method = "playSound", at = @At("HEAD"))
	private void version$showSubtitle(final ISound sound, final CallbackInfo ci) {
		ClientProxy.subtitles().onSound(sound);
	}
}
