package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.HighContrast;
import net.minecraftforge.fml.client.config.GuiUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Draws tooltips in {@link HighContrast}. */
@Mixin(value = GuiUtils.class, remap = false)
public abstract class TooltipColorMixin {
	private static final String DRAW = "Lnet/minecraftforge/fml/client/config/GuiUtils;drawGradientRect(IIIIIII)V";

	@ModifyArg(method = "drawHoveringText", index = 5, at = @At(value = "INVOKE", target = DRAW))
	private static int version$startColor(final int color) {
		return HighContrast.tooltipColor(color);
	}

	@ModifyArg(method = "drawHoveringText", index = 6, at = @At(value = "INVOKE", target = DRAW))
	private static int version$endColor(final int color) {
		return HighContrast.tooltipColor(color);
	}
}
