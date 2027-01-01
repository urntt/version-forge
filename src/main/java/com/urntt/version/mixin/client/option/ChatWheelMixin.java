package com.urntt.version.mixin.client.option;

import com.urntt.version.client.input.MouseWheel;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Applies the options of the wheel to the chat: an event scrolls at most as far as in 1.8.9. */
@Mixin(GuiChat.class)
public abstract class ChatWheelMixin {
	@Unique
	private static final double VERSION$LINES = 7.0;

	@ModifyArg(method = "handleMouseInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiNewChat;scroll(I)V"))
	private int version$scrollLines(final int vanilla) {
		if (MouseWheel.isUsual()) {
			return vanilla;
		}
		double turned = MathHelper.clamp_double(MouseWheel.turned(), -1.0, 1.0);
		return (int) (GuiScreen.isShiftKeyDown() ? turned : turned * VERSION$LINES);
	}
}
