package com.urntt.version.mixin.client.hud;

import com.urntt.version.client.hud.InventoryEffects;
import com.urntt.version.feature.Features;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.InventoryEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the list of {@link Features#INVENTORY_EFFECTS} behind the tooltips of the inventory's items. */
@Mixin(GuiContainer.class)
public abstract class ContainerScreenMixin {
	@Inject(method = "drawScreen", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/client/gui/inventory/GuiContainer;drawGuiContainerBackgroundLayer(FII)V"))
	private void version$drawEffects(final int mouseX, final int mouseY, final float partialTicks, final CallbackInfo ci) {
		if ((Object) this instanceof InventoryEffectRenderer && InventoryEffects.areNewer()) {
			InventoryEffects.draw((GuiContainer) (Object) this);
		}
	}
}
