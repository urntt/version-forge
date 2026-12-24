package com.urntt.version.potion;

import net.minecraft.item.ItemStack;

/** An arrow, which may be tipped, or a thrown potion, which may linger. Clients with the mod learn of it. */
public interface CarriesPotion {
	/** The tipped arrow or the lingering potion that it is, or {@code null} for an ordinary one. */
	ItemStack version$potion();

	void version$setPotion(ItemStack potion);
}
