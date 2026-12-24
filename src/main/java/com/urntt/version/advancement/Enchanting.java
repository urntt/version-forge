package com.urntt.version.advancement;

import net.minecraft.item.ItemStack;

/** An item that a player enchanted, and the levels it cost. */
public final class Enchanting {
	final ItemStack item;
	final int levels;

	public Enchanting(final ItemStack item, final int levels) {
		this.item = item;
		this.levels = levels;
	}
}
