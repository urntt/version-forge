package com.urntt.version.gametest.mixin;

import com.urntt.version.gametest.PlayedSounds;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records the sounds the client plays. */
@Mixin(SoundHandler.class)
public abstract class SoundHandlerMixin {
	@Inject(method = "playSound", at = @At("HEAD"))
	private void version$recordSound(final ISound sound, final CallbackInfo info) {
		PlayedSounds.record(sound);
	}
}
