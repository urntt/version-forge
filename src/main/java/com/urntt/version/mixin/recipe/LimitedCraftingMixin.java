package com.urntt.version.mixin.recipe;

import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.recipe.RecipeEvents;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerPlayer;
import net.minecraft.inventory.ContainerWorkbench;
import net.minecraft.inventory.IInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** With {@link NewerGameRule#DO_LIMITED_CRAFTING}, nothing comes out of a recipe that the player does not know. */
@Mixin({ContainerWorkbench.class, ContainerPlayer.class})
public abstract class LimitedCraftingMixin extends Container {
	@Inject(method = "onCraftMatrixChanged", at = @At("RETURN"))
	private void version$holdBack(final IInventory grid, final CallbackInfo ci) {
		RecipeEvents.holdBack(this, this.getSlot(0));
	}
}
