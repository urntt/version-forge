package com.urntt.version.hand;

import net.minecraft.item.ItemStack;

/** The inventory of a player, which also keeps what they hold in their offhand. */
public interface OffhandHolder {
	/** Only {@link Offhand} calls this. */
	ItemStack version$getOffhand();

	/** Only {@link Offhand} calls this. */
	void version$setOffhand(ItemStack stack);
}
