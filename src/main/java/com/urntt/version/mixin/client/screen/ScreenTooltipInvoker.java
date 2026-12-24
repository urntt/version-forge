package com.urntt.version.mixin.client.screen;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GuiScreen.class)
public interface ScreenTooltipInvoker {
	@Invoker("renderToolTip")
	void version$drawTooltip(ItemStack stack, int x, int y);
}
