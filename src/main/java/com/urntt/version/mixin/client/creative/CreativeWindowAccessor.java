package com.urntt.version.mixin.client.creative;

import java.util.List;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The items that the creative inventory shows; its container is not public. */
@Mixin(targets = "net.minecraft.client.gui.inventory.GuiContainerCreative$ContainerCreative")
public interface CreativeWindowAccessor {
	@Accessor("itemList")
	List<ItemStack> version$items();
}
