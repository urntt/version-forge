package com.urntt.version.gametest.mixin;

import com.urntt.version.gametest.DrawnTexts;
import net.minecraft.client.gui.FontRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells {@link DrawnTexts} what is written. */
@Mixin(FontRenderer.class)
public abstract class FontRendererMixin {
	@Inject(method = "drawString(Ljava/lang/String;FFIZ)I", at = @At("HEAD"))
	private void version$record(final String text, final float x, final float y, final int color, final boolean hasShadow,
			final CallbackInfoReturnable<Integer> info) {
		DrawnTexts.record(text, x, y, color, hasShadow);
	}
}
