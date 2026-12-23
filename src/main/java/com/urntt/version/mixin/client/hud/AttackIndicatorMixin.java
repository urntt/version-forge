package com.urntt.version.mixin.client.hud;

import com.urntt.version.client.hud.AttackIndicator;
import com.urntt.version.combat.AttackStrength;
import com.urntt.version.feature.Features;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.GuiIngameForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The bar of {@link Features#ATTACK_COOLDOWN} below the crosshair, drawn with its blending. */
@Mixin(value = GuiIngameForge.class, remap = false)
public abstract class AttackIndicatorMixin {
	@Inject(method = "renderCrosshairs", at = @At(value = "INVOKE", remap = true, shift = At.Shift.AFTER,
			target = "Lnet/minecraftforge/client/GuiIngameForge;drawTexturedModalRect(IIIIII)V"))
	private void version$drawIndicator(final int width, final int height, final CallbackInfo info) {
		Minecraft minecraft = Minecraft.getMinecraft();
		if (AttackStrength.counts(minecraft.thePlayer)) {
			AttackIndicator.draw(minecraft, width, height);
		}
	}
}
