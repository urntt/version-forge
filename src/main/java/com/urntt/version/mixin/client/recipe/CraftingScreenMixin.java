package com.urntt.version.mixin.client.recipe;

import com.urntt.version.feature.Features;
import com.urntt.version.mixin.client.hud.ContainerScreenAccessor;
import net.minecraft.client.gui.inventory.GuiCrafting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** {@link Features#RECIPE_BOOK}: draws the window where its slots are. 1.8.9 draws it in the middle in any case. */
@Mixin(GuiCrafting.class)
public abstract class CraftingScreenMixin {
	@ModifyArg(method = "drawGuiContainerBackgroundLayer",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/inventory/GuiCrafting;drawTexturedModalRect(IIIIII)V"), index = 0)
	private int version$drawWindowAtSlots(final int middle) {
		return ((ContainerScreenAccessor) this).version$getLeft();
	}
}
