package com.urntt.version.potion;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

/** Eight arrows around a lingering potion ({@code ImbueRecipe}). */
public final class TippedArrowRecipe implements IRecipe {
	private static final int SIDE = 3;
	private static final int MIDDLE = 4;
	private static final int COUNT = SIDE * SIDE - 1;

	@Override
	public boolean matches(final InventoryCrafting grid, final World world) {
		if (VersionRules.version(Features.TIPPED_ARROWS, world) != GameVersion.V26_4_1 || grid.getWidth() != SIDE || grid.getHeight() != SIDE) {
			return false;
		}
		for (int slot = 0; slot < SIDE * SIDE; slot++) {
			ItemStack stack = grid.getStackInSlot(slot);
			if (slot == MIDDLE ? !PotionItems.isLingering(stack)
					: stack == null || stack.getItem() != Items.arrow || PotionItems.isTipped(stack)) {
				return false;
			}
		}
		return true;
	}

	@Override
	public ItemStack getCraftingResult(final InventoryCrafting grid) {
		return PotionItems.tipped(grid.getStackInSlot(MIDDLE), COUNT);
	}

	@Override
	public int getRecipeSize() {
		return SIDE * SIDE;
	}

	/** Depends on the potion. */
	@Override
	public ItemStack getRecipeOutput() {
		return null;
	}

	@Override
	public ItemStack[] getRemainingItems(final InventoryCrafting grid) {
		return ForgeHooks.defaultRecipeGetRemainingItems(grid);
	}
}
