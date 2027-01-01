package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.TextBackground;
import net.minecraft.client.gui.GuiChat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Applies {@link com.urntt.version.client.option.NewerOption#TEXT_BACKGROUND_PLACE} to the field for a message. */
@Mixin(GuiChat.class)
public abstract class ChatFieldBackgroundMixin {
	@ModifyArg(method = "drawScreen", index = 4, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiChat;drawRect(IIIII)V", ordinal = 0))
	private int version$background(final int vanilla) {
		return TextBackground.of(vanilla);
	}
}
