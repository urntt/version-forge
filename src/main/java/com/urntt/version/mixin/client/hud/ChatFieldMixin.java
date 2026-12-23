package com.urntt.version.mixin.client.hud;

import com.urntt.version.client.hud.ChatLength;
import net.minecraft.client.gui.GuiChat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** {@link ChatLength} while the player types. */
@Mixin(GuiChat.class)
public abstract class ChatFieldMixin {
	@ModifyArg(method = "initGui", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiTextField;setMaxStringLength(I)V"))
	private int version$allowed(final int vanilla) {
		return ChatLength.allowed(vanilla);
	}
}
