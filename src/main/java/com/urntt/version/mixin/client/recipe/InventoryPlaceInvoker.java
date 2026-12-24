package com.urntt.version.mixin.client.recipe;

import net.minecraft.client.renderer.InventoryEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Puts the inventory where its list of status effects leaves room for it. */
@Mixin(InventoryEffectRenderer.class)
public interface InventoryPlaceInvoker {
	@Invoker("updateActivePotionEffects")
	void version$placeWindow();
}
