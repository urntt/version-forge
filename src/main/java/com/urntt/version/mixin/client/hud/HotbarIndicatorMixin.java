package com.urntt.version.mixin.client.hud;

import com.urntt.version.client.hud.AttackIndicator;
import com.urntt.version.feature.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.ScaledResolution;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The charge of {@link Features#ATTACK_COOLDOWN} next to the hotbar. */
@Mixin(GuiIngame.class)
public abstract class HotbarIndicatorMixin {
	@Shadow
	@Final
	protected Minecraft mc;

	@Inject(method = "renderTooltip", at = @At("RETURN"))
	private void version$drawIndicator(final ScaledResolution window, final float partialTicks, final CallbackInfo info) {
		AttackIndicator.drawAtHotbar(this.mc.thePlayer, window.getScaledWidth(), window.getScaledHeight());
	}
}
