package com.urntt.version.mixin.client.sound;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import java.util.Map;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.audio.SoundEventAccessorComposite;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.client.audio.SoundPoolEntry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#SOUNDS} and {@link Features#BLOCK_SOUNDS}: takes the newer release's files for the sounds that play. */
@Mixin(SoundManager.class)
public abstract class SoundReplacementMixin {
	@Shadow
	@Final
	private Map<ISound, Integer> delayedSounds;

	@Shadow
	public abstract void playDelayedSound(ISound sound, int delay);

	@Inject(method = "playSound", at = @At("HEAD"), cancellable = true)
	private void version$waitForBlock(final ISound sound, final CallbackInfo ci) {
		// The game plays a sound that has waited before it takes it off the list, to which nothing can be added meanwhile.
		if (!this.delayedSounds.containsKey(sound) && ClientProxy.soundReplacements().shouldWait(sound)) {
			this.playDelayedSound(sound, 1);
			ci.cancel();
		}
	}

	@Redirect(method = "playSound", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/audio/SoundEventAccessorComposite;cloneEntry()Lnet/minecraft/client/audio/SoundPoolEntry;"))
	private SoundPoolEntry version$takeNewerFile(final SoundEventAccessorComposite event, final ISound sound) {
		SoundPoolEntry entry = ClientProxy.soundReplacements().entry(sound, event.cloneEntry());
		if (event.getSoundCategory() == SoundCategory.MUSIC) {
			ClientProxy.songToast().onSong(sound, entry.getSoundPoolEntryLocation().getResourcePath());
		}
		return entry;
	}

	@ModifyArg(method = "playSound", index = 9, at = @At(value = "INVOKE", remap = false,
			target = "newSource(ZLjava/lang/String;Ljava/net/URL;Ljava/lang/String;ZFFFIF)V"))
	private float version$rangeNewerSound(final float range) {
		return ClientProxy.soundReplacements().range(range);
	}

	@ModifyArg(method = "playSound", index = 9, at = @At(value = "INVOKE", remap = false,
			target = "newStreamingSource(ZLjava/lang/String;Ljava/net/URL;Ljava/lang/String;ZFFFIF)V"))
	private float version$rangeNewerStream(final float range) {
		return ClientProxy.soundReplacements().range(range);
	}
}
