package com.urntt.version.mixin.client.sound;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#MUSIC}: the newer music goes on while the game is paused. */
@Mixin(SoundManager.class)
public abstract class PausedMusicMixin {
	@Redirect(method = "pauseAllSounds", at = @At(value = "INVOKE", remap = false, target = "Ljava/util/Map;keySet()Ljava/util/Set;"))
	private Set<String> version$keepMusic(final Map<String, ISound> playing) {
		return playing.entrySet().stream().filter(sound -> !ClientProxy.newerMusic().playsInPause(sound.getValue())).map(Map.Entry::getKey)
				.collect(Collectors.toSet());
	}
}
