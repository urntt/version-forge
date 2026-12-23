package com.urntt.version.enchantment;

import java.util.Random;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;

/** What the game is enchanting an item for, as far as it matters to {@link NewerEnchantment}. */
public enum LootSource {
	/** Fished items can have more enchantments than those from an enchanting table. */
	FISHING,
	/** The mod does not change what the world is made with. */
	CHEST;

	/** The server and the client of a singleplayer game may both enchant something. */
	private static final ThreadLocal<LootSource> CURRENT = new ThreadLocal<>();

	/** The one of the item that this thread enchants, or null for any other. */
	static LootSource current() {
		return CURRENT.get();
	}

	/** Enchants {@code stack} as an enchanting table does for {@code cost} levels. */
	public ItemStack enchant(final Random random, final ItemStack stack, final int cost) {
		CURRENT.set(this);
		try {
			return EnchantmentHelper.addRandomEnchantment(random, stack, cost);
		} finally {
			CURRENT.remove();
		}
	}
}
