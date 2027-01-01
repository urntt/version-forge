package com.urntt.version.mixin.client.sound;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import net.minecraft.client.audio.MusicTicker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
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
}
