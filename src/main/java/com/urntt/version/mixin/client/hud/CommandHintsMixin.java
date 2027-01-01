package com.urntt.version.mixin.client.hud;

import com.google.common.collect.ObjectArrays;
import com.urntt.version.VersionRules;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.hud.CommandHints;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraftforge.client.ClientCommandHandler;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shows {@link CommandHints} above the chat field. */
@Mixin(GuiChat.class)
public abstract class CommandHintsMixin extends GuiScreen {
	@Shadow
	protected GuiTextField inputField;

	/** Null while the feature follows 1.8.9. */
	@Unique
	private CommandHints version$hints;

	@Shadow
	private void sendAutocompleteRequest(final String start, final String lastWord) {
	}

	@Inject(method = "initGui", at = @At("RETURN"))
	private void version$start(final CallbackInfo ci) {
		this.version$hints = VersionRules.client(Features.COMMAND_HINTS) == GameVersion.V26_4_1
				? new CommandHints(this.inputField, this.fontRendererObj, this.height, start -> this.sendAutocompleteRequest(start, start)) : null;
	}

	@Inject(method = "updateScreen", at = @At("RETURN"))
	private void version$tick(final CallbackInfo ci) {
		if (this.version$hints != null) {
			this.version$hints.tick();
		}
	}

	@Inject(method = "keyTyped", at = @At("HEAD"), cancellable = true)
	private void version$useKey(final char letter, final int key, final CallbackInfo ci) {
		if (this.version$hints != null && this.version$hints.onKey(key)) {
			ci.cancel();
		}
	}

	@Inject(method = "keyTyped", at = @At("RETURN"))
	private void version$noticeTyping(final char letter, final int key, final CallbackInfo ci) {
		if (this.version$hints != null) {
			this.version$hints.onTyped(key);
		}
	}

	/** Links in the chat put their text into the field. */
	@Inject(method = "setText", at = @At("RETURN"))
	private void version$noticeText(final String text, final boolean replaces, final CallbackInfo ci) {
		if (this.version$hints != null) {
			this.version$hints.onTyped(Keyboard.KEY_NONE);
		}
	}

	@Inject(method = "onAutocompleteResponse", at = @At("HEAD"), cancellable = true)
	private void version$takeAnswer(final String[] words, final CallbackInfo ci) {
		if (this.version$hints != null) {
			// Forge's commands of the client.
			String[] own = ClientCommandHandler.instance.latestAutoComplete;
			this.version$hints.onAnswer(own == null ? words : ObjectArrays.concat(own, words, String.class));
			ci.cancel();
		}
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void version$click(final int x, final int y, final int button, final CallbackInfo ci) {
		if (this.version$hints != null && button == 0 && this.version$hints.onClick(x, y)) {
			ci.cancel();
		}
	}

	/** Each step of the wheel moves the list by a line. It never comes together with a button. */
	@Inject(method = "handleMouseInput", at = @At("HEAD"), cancellable = true)
	private void version$scroll(final CallbackInfo ci) {
		int lines = this.version$hints == null ? 0 : ClientProxy.mouseWheel().steps();
		if (lines != 0 && this.version$hints.onWheel(Mouse.getEventX() * this.width / this.mc.displayWidth,
				this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1, lines)) {
			ci.cancel();
		}
	}

	@Inject(method = "drawScreen", at = @At("RETURN"))
	private void version$draw(final int mouseX, final int mouseY, final float partialTicks, final CallbackInfo ci) {
		if (this.version$hints != null) {
			this.version$hints.draw(mouseX, mouseY);
		}
	}
}
