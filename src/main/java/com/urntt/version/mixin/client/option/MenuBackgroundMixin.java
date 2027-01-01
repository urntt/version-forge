package com.urntt.version.mixin.client.option;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.option.HighContrast;
import com.urntt.version.client.option.MenuBlur;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the {@link MenuBlur}, and in {@link HighContrast}. */
@Mixin(GuiScreen.class)
public abstract class MenuBackgroundMixin {
	private static final String DRAW = "Lnet/minecraft/client/gui/GuiScreen;drawGradientRect(IIIIII)V";

	@Shadow
	public Minecraft mc;

	@Inject(method = "drawWorldBackground", at = @At("HEAD"))
	private void version$blur(final int tint, final CallbackInfo info) {
		ClientProxy.menuBlur().beforeBackground(this.mc, (GuiScreen) (Object) this);
	}

	@ModifyArg(method = "drawWorldBackground", index = 4, at = @At(value = "INVOKE", target = DRAW))
	private int version$upperColor(final int color) {
		return HighContrast.menuColor(color, MenuBlur.belongsToWorld((GuiScreen) (Object) this));
	}

	@ModifyArg(method = "drawWorldBackground", index = 5, at = @At(value = "INVOKE", target = DRAW))
	private int version$lowerColor(final int color) {
		return HighContrast.menuColor(color, MenuBlur.belongsToWorld((GuiScreen) (Object) this));
	}
}
