package com.urntt.version.mixin.client.sound;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.sound.MusicFrequency;
import com.urntt.version.client.sound.PlayingSongs;
import com.urntt.version.feature.Features;
import java.util.Random;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MusicTicker;
import net.minecraft.client.audio.SoundHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#MUSIC}: leaves the background music to the mod. The credits start theirs themselves. */
@Mixin(MusicTicker.class)
public abstract class MusicTickerMixin {
	@Inject(method = {"update", "func_181558_a"}, at = @At("HEAD"), cancellable = true)
	private void version$playNewerMusic(final CallbackInfo ci) {
		if (ClientProxy.newerMusic().isOn()) {
			ci.cancel();
		}
	}

	@Redirect(method = "update", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/audio/SoundHandler;isSoundPlaying(Lnet/minecraft/client/audio/ISound;)Z"))
	private boolean version$keepStartingSong(final SoundHandler sounds, final ISound song) {
		return PlayingSongs.isPlaying(sounds, song);
	}

	/** The break after a song; the first of the two is the one after a song that another kind of music has ended. */
	@Redirect(method = "update", at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/util/MathHelper;getRandomIntegerInRange(Ljava/util/Random;II)I"))
	private int version$chooseDelay(final Random random, final int shortest, final int longest) {
		return MusicFrequency.delay(random, shortest, longest);
	}
}
