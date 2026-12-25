package com.urntt.version.client.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.mixin.client.sound.PlayingSoundsAccessor;
import com.urntt.version.mixin.client.sound.SoundManagerAccessor;
import com.urntt.version.network.StopSoundPayload;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundEventAccessorComposite;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.util.ResourceLocation;

/** {@link Features#DISPLAY_COMMANDS}: ends the sounds that {@code /stopsound} names. */
public final class StoppedSounds {
	private StoppedSounds() {
	}

	public static void stop(final StopSoundPayload stopped) {
		SoundHandler handler = Minecraft.getMinecraft().getSoundHandler();
		SoundManager manager = ((SoundManagerAccessor) handler).version$sounds();
		PlayingSoundsAccessor sounds = (PlayingSoundsAccessor) manager;
		sounds.version$delayed().keySet().removeIf(sound -> isMeant(handler, sound, stopped));
		for (ISound sound : new ArrayList<>(sounds.version$playing().values())) {
			if (isMeant(handler, sound, stopped)) {
				manager.stopSound(sound);
			}
		}
	}

	private static boolean isMeant(final SoundHandler handler, final ISound sound, final StopSoundPayload stopped) {
		if (!stopped.sound.isEmpty() && !sound.getSoundLocation().equals(new ResourceLocation(stopped.sound))) {
			return false;
		}
		SoundEventAccessorComposite event = stopped.source.isEmpty() ? null : handler.getSound(sound.getSoundLocation());
		return stopped.source.isEmpty() || event != null && event.getSoundCategory().getCategoryName().equals(stopped.source);
	}
}
