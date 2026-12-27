package com.urntt.version.hand;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** The weapons of other mods that take both hands, as the newer game's crossbow does. */
public final class TwoHandedItems {
	private static final Map<Item, Predicate<ItemStack>> LOADED = new HashMap<>();

	private TwoHandedItems() {
	}

	/** @param isLoaded tells whether one of them takes both hands even while nobody uses it */
	public static void add(final Item weapon, final Predicate<ItemStack> isLoaded) {
		LOADED.put(weapon, isLoaded);
	}

	public static boolean isOne(final ItemStack stack) {
		return stack != null && LOADED.containsKey(stack.getItem());
	}

	public static boolean isLoaded(final ItemStack stack) {
		return isOne(stack) && LOADED.get(stack.getItem()).test(stack);
	}
}
