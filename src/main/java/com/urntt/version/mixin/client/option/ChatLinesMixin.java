package com.urntt.version.mixin.client.option;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.hud.ChatLines;
import com.urntt.version.client.option.TextBackground;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.util.MathHelper;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies the options of the chat. */
@Mixin(GuiNewChat.class)
public abstract class ChatLinesMixin {
	@Shadow
	@Final
	private Minecraft mc;

	@Shadow
	public abstract int getChatWidth();

	@Shadow
	public abstract float getChatScale();

	@Inject(method = "clearChatMessages", at = @At("HEAD"))
	private void version$forgetWaiting(final CallbackInfo ci) {
		ClientProxy.delayedChat().clear();
	}

	@ModifyConstant(method = {"drawChat", "getLineCount"}, constant = @Constant(intValue = 9))
	private int version$lineHeight(final int vanilla) {
		return ChatLines.height();
	}

	@ModifyConstant(method = "drawChat", constant = @Constant(intValue = 8))
	private int version$textTop(final int vanilla) {
		return ChatLines.textTop();
	}

	/** The scroll bar. */
	@Redirect(method = "drawChat", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/client/gui/FontRenderer;FONT_HEIGHT:I"))
	private int version$fontHeight(final FontRenderer font) {
		return ChatLines.fontHeight(font.FONT_HEIGHT);
	}

	/** Which line is below the mouse. */
	@Redirect(method = "getChatComponent", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/client/gui/FontRenderer;FONT_HEIGHT:I"))
	private int version$pointedLineHeight(final FontRenderer font) {
		return ChatLines.height();
	}

	@ModifyArg(method = "drawChat", index = 4,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiNewChat;drawRect(IIIII)V", ordinal = 0))
	private int version$background(final int vanilla) {
		return TextBackground.ofChat(vanilla);
	}

	@Inject(method = "drawChat",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;scale(FFF)V", shift = At.Shift.AFTER))
	private void version$drawWaiting(final int ticks, final CallbackInfo ci) {
		ClientProxy.delayedChat().draw(MathHelper.ceiling_float_int(this.getChatWidth() / this.getChatScale()),
				this.mc.gameSettings.chatOpacity * 0.9F + 0.1F);
	}
}
