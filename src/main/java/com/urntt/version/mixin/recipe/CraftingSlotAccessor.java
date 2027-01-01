package com.urntt.version.mixin.recipe;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.SlotCrafting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Who crafts, which the window of a crafting table does not know, and with what. */
@Mixin(SlotCrafting.class)
public interface CraftingSlotAccessor {
	@Accessor("thePlayer")
	EntityPlayer version$getPlayer();

	@Accessor("craftMatrix")
	InventoryCrafting version$getGrid();
}
