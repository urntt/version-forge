package com.urntt.version.mixin.client.screen;

import net.minecraft.client.gui.GuiMerchant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiMerchant.class)
public interface MerchantScreenAccessor {
	@Accessor("selectedMerchantRecipe")
	void version$select(int trade);
}
