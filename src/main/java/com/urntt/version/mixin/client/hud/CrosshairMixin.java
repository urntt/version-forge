package com.urntt.version.mixin.client.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#CROSSHAIR_F5}: whether there is a crosshair in third person. */
@Mixin(GuiIngame.class)
public abstract class CrosshairMixin {
	@Shadow
	@Final
	protected Minecraft mc;

	@Inject(method = "showCrosshair", at = @At("HEAD"), cancellable = true)
	private void version$onlyInFirstPerson(final CallbackInfoReturnable<Boolean> cir) {
		if (this.mc.gameSettings.thirdPersonView != 0 && VersionRules.client(Features.CROSSHAIR_F5) == GameVersion.V26_4_1) {
			cir.setReturnValue(false);
		}
	}
}
