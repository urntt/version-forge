package com.urntt.version.mixin.client.hud;

import com.urntt.version.client.hud.GuiScales;
import com.urntt.version.feature.Features;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#GUI_SCALE}: what the button in the video settings does and says. */
@Mixin(GameSettings.class)
public abstract class GuiScaleMixin {
	@Shadow
	public int guiScale;

	@Shadow
	public abstract void saveOptions();

	@Inject(method = "setOptionValue", at = @At("HEAD"), cancellable = true)
	private void version$chooseScale(final GameSettings.Options option, final int step, final CallbackInfo ci) {
		if (option == GameSettings.Options.GUI_SCALE && GuiScales.areAllThere()) {
			this.guiScale = GuiScales.next(this.guiScale, step);
			this.saveOptions();
			ci.cancel();
		}
	}

	@Inject(method = "getKeyBinding", at = @At("HEAD"), cancellable = true)
	private void version$nameScale(final GameSettings.Options option, final CallbackInfoReturnable<String> cir) {
		if (option == GameSettings.Options.GUI_SCALE && GuiScales.areAllThere()) {
			cir.setReturnValue(I18n.format(option.getEnumString()) + ": " + GuiScales.label(this.guiScale));
		}
	}
}
