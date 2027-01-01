package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.TextBackground;
import net.minecraft.client.gui.FontRenderer;
import net.minecraftforge.client.GuiIngameForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Gives {@link com.urntt.version.client.option.NewerOption#TEXT_BACKGROUND_PLACE}'s background to the texts that have none in 1.8.9. */
@Mixin(value = GuiIngameForge.class, remap = false)
public abstract class TextBackgroundMixin {
	@Redirect(method = "renderToolHightlight", at = @At(value = "INVOKE", remap = true,
			target = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;FFI)I"))
	private int version$drawBehindItemName(final FontRenderer font, final String name, final float x, final float y, final int color) {
		TextBackground.draw(font, name, (int) x, (int) y, color);
		return font.drawStringWithShadow(name, x, y, color);
	}

	@Redirect(method = "renderTitle", at = @At(value = "INVOKE", remap = true,
			target = "Lnet/minecraft/client/gui/FontRenderer;drawString(Ljava/lang/String;FFIZ)I"))
	private int version$drawBehindTitle(final FontRenderer font, final String title, final float x, final float y, final int color,
			final boolean hasShadow) {
		TextBackground.draw(font, title, (int) x, (int) y, color);
		return font.drawString(title, x, y, color, hasShadow);
	}
}
