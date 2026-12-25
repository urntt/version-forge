package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.ChatDrafts;
import com.urntt.version.client.option.DraftField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps and shows {@link ChatDrafts}. */
@Mixin(GuiChat.class)
public abstract class ChatDraftMixin {
	@Shadow
	protected GuiTextField inputField;
	@Shadow
	private String defaultInputFieldText;

	/** The draft that the player has not changed yet, or an empty text. */
	@Unique
	private String version$draft = "";
	@Unique
	private boolean version$wasSent;
	@Unique
	private boolean version$isReplacement;

	/** OptiFine replaces the chat that opens with one of its own, which starts with the same text. */
	@Inject(method = "<init>(Ljava/lang/String;)V", at = @At("RETURN"))
	private void version$takeOver(final String text, final CallbackInfo ci) {
		GuiScreen open = Minecraft.getMinecraft().currentScreen;
		if (open instanceof GuiChat) {
			this.version$isReplacement = true;
			this.version$draft = ((ChatDraftMixin) (Object) open).version$draft;
		}
	}

	@Inject(method = "initGui", at = @At("RETURN"))
	private void version$showDraft(final CallbackInfo ci) {
		if (this.version$isReplacement) {
			this.version$mark();
		} else if (ChatDrafts.isPlain(this.defaultInputFieldText)) {
			this.version$draft = ChatDrafts.find(this.defaultInputFieldText);
			if (!this.version$draft.isEmpty()) {
				this.inputField.setText(this.version$draft);
				this.version$mark();
			}
		}
	}

	/** The key that deletes a letter deletes a whole draft. */
	@Inject(method = "keyTyped", at = @At("HEAD"), cancellable = true)
	private void version$deleteDraft(final char letter, final int key, final CallbackInfo ci) {
		if (key == Keyboard.KEY_BACK && !this.version$draft.isEmpty()) {
			this.inputField.setText("");
			this.version$mark();
			ci.cancel();
		}
		this.version$wasSent = key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER;
	}

	@Inject(method = "keyTyped", at = @At("RETURN"))
	private void version$noticeEdit(final CallbackInfo ci) {
		this.version$mark();
	}

	@Inject(method = "onGuiClosed", at = @At("RETURN"))
	private void version$keepDraft(final CallbackInfo ci) {
		ChatDrafts.onClosed(this.inputField.getText(), this.version$wasSent);
	}

	/** A draft becomes a message like any other once it is edited. */
	@Unique
	private void version$mark() {
		if (!this.inputField.getText().equals(this.version$draft)) {
			this.version$draft = "";
		}
		((DraftField) this.inputField).version$setDraft(!this.version$draft.isEmpty());
	}
}
