package com.urntt.version.mixin.client.hud;

import com.urntt.version.client.hud.GuiScales;
import com.urntt.version.feature.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * {@link Features#GUI_SCALE}: 1.8.9 only has even sizes in languages like Chinese, whose characters are drawn at half their
 * size. In 26.4.1 only the option to use that font for every language does this.
 */
@Mixin(ScaledResolution.class)
public abstract class ScreenSizeMixin {
	@Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;isUnicode()Z"))
	private boolean version$needsEvenSize(final Minecraft minecraft) {
		return GuiScales.areAllThere() ? minecraft.gameSettings.forceUnicodeFont : minecraft.isUnicode();
	}
}
