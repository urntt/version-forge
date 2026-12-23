package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.ToggledKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells {@link ToggledKeys} when the last screen closes. */
@Mixin(Minecraft.class)
public abstract class ClosedScreenMixin {
	@Inject(method = "displayGuiScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/audio/SoundHandler;resumeSounds()V"))
	private void version$restoreKeys(final GuiScreen screen, final CallbackInfo ci) {
		ToggledKeys.onScreenClosed();
	}
}
