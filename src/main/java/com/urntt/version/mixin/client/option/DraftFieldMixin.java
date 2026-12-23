package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.DraftField;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.EnumChatFormatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(GuiTextField.class)
public abstract class DraftFieldMixin implements DraftField {
	@Unique
	private boolean version$isDraft;

	@Override
	public void version$setDraft(final boolean isDraft) {
		this.version$isDraft = isDraft;
	}

	@ModifyArg(method = "drawTextBox", index = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;FFI)I"))
	private String version$formatDraft(final String text) {
		return this.version$isDraft && !text.isEmpty() ? EnumChatFormatting.GRAY.toString() + EnumChatFormatting.ITALIC + text : text;
	}
}
