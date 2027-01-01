package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.TextBackground;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiSpectator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Does the same as {@link TextBackgroundMixin} for what the menu of spectators says. */
@Mixin(GuiSpectator.class)
public abstract class SpectatorTextMixin {
	@Redirect(method = "renderSelectedItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;FFI)I"))
	private int version$drawBehind(final FontRenderer font, final String text, final float x, final float y, final int color) {
		TextBackground.draw(font, text, (int) x, (int) y, color);
		return font.drawStringWithShadow(text, x, y, color);
	}
}
