package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.NewerOption;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.client.audio.SoundPoolEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies {@link NewerOption#INTERFACE_VOLUME} to the sounds of buttons, and of messages in the corner of the screen. */
@Mixin(SoundManager.class)
public abstract class InterfaceVolumeMixin {
	@Inject(method = "getNormalizedVolume", at = @At("RETURN"), cancellable = true)
	private void version$scaleVolume(final ISound sound, final SoundPoolEntry entry, final SoundCategory category,
			final CallbackInfoReturnable<Float> cir) {
		String event = sound.getSoundLocation().getResourcePath();
		if (event.startsWith("gui.") || event.startsWith("ui.toast.")) {
			cir.setReturnValue(cir.getReturnValueF() * NewerOption.INTERFACE_VOLUME.share());
		}
	}
}
