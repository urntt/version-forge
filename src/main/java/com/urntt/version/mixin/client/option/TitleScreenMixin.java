package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.NewerOption;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiMainMenu;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies {@link NewerOption#HIDE_SPLASH_TEXTS} and {@link NewerOption#PANORAMA_SPEED}. */
@Mixin(GuiMainMenu.class)
public abstract class TitleScreenMixin {
	/** How many ticks the panorama has turned for, in this tick and in the one before. */
	@Unique
	private float version$turned;
	@Unique
	private float version$previousTurned;

	@Redirect(method = "drawScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiMainMenu;drawCenteredString(Lnet/minecraft/client/gui/FontRenderer;Ljava/lang/String;III)V"))
	private void version$drawSplashText(final GuiMainMenu screen, final FontRenderer font, final String text, final int x, final int y, final int color) {
		if (!NewerOption.HIDE_SPLASH_TEXTS.isOn()) {
			screen.drawCenteredString(font, text, x, y, color);
		}
	}

	@Inject(method = "updateScreen", at = @At("HEAD"))
	private void version$turn(final CallbackInfo info) {
		this.version$previousTurned = this.version$turned;
		this.version$turned += NewerOption.PANORAMA_SPEED.share();
	}

	@Redirect(method = "drawPanorama", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/client/gui/GuiMainMenu;panoramaTimer:I"))
	private int version$leaveOutVanillasTurn(final GuiMainMenu screen) {
		return 0;
	}

	@ModifyVariable(method = "drawPanorama", at = @At("HEAD"), argsOnly = true)
	private float version$turnedFor(final float partialTicks) {
		return this.version$previousTurned + (this.version$turned - this.version$previousTurned) * partialTicks;
	}
}
