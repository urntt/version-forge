package com.urntt.version.client.recipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.item.ItemStack;

/** What there is to craft with, by kind. */
final class Supplies {
	private static final int NONE = -1;
	private static final int LARGEST_STACK = 64;

	private final List<ItemStack> kinds = new ArrayList<>();
	private final List<Integer> amounts = new ArrayList<>();

	/** As in 26.4.1, worn, enchanted, and named items are kept from being used up. */
	static boolean isUsable(final ItemStack stack) {
		return stack != null && !stack.isItemDamaged() && !stack.isItemEnchanted() && !stack.hasDisplayName();
	}

	static boolean isSameKind(final ItemStack stack, final ItemStack other) {
		return stack.isItemEqual(other) && ItemStack.areItemStackTagsEqual(stack, other);
	}

	void add(final ItemStack stack) {
		if (!isUsable(stack)) {
			return;
		}
		for (int kind = 0; kind < this.kinds.size(); kind++) {
			if (isSameKind(this.kinds.get(kind), stack)) {
				this.amounts.set(kind, this.amounts.get(kind) + stack.stackSize);
				return;
			}
		}
		this.kinds.add(stack.copy());
		this.amounts.add(stack.stackSize);
	}

	boolean isSameAs(final Supplies other) {
		if (other == null || !this.amounts.equals(other.amounts)) {
			return false;
		}
		for (int kind = 0; kind < this.kinds.size(); kind++) {
			if (!isSameKind(this.kinds.get(kind), other.kinds.get(kind))) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Which kind goes into each cell of {@code recipe} so that it can be crafted a number of times, or null if there is not
	 * enough. A kind is only taken for a cell if there is enough of it for all of the times.
	 */
	ItemStack[] choose(final BookRecipe recipe, final int times) {
		int[] chosen = new int[recipe.cellCount()];
		Arrays.fill(chosen, NONE);
		for (int cell = 0; cell < chosen.length; cell++) {
			if (!recipe.isEmpty(cell) && !this.choose(recipe, times, cell, chosen, new boolean[this.kinds.size()])) {
				return null;
			}
		}
		ItemStack[] stacks = new ItemStack[chosen.length];
		for (int cell = 0; cell < chosen.length; cell++) {
			stacks[cell] = chosen[cell] == NONE ? null : this.kinds.get(chosen[cell]);
		}
		return stacks;
	}

	/** Finds a kind for a cell, for which other cells may have to change to another kind. */
	private boolean choose(final BookRecipe recipe, final int times, final int cell, final int[] chosen, final boolean[] isTried) {
		for (int kind = 0; kind < this.kinds.size(); kind++) {
			if (isTried[kind] || !recipe.accepts(cell, this.kinds.get(kind))) {
				continue;
			}
			isTried[kind] = true;
			int left = this.amounts.get(kind) / times;
			for (int user : chosen) {
				left -= user == kind ? 1 : 0;
			}
			for (int user = 0; user < chosen.length && left <= 0; user++) {
				if (chosen[user] == kind && this.choose(recipe, times, user, chosen, isTried)) {
					left++;
				}
			}
			if (left > 0) {
				chosen[cell] = kind;
				return true;
			}
		}
		return false;
	}

	/** How often {@code recipe} can be crafted with what fits into the grid at once. */
	int most(final BookRecipe recipe) {
		int times = LARGEST_STACK;
		while (times > 0 && this.choose(recipe, times) == null) {
			times--;
		}
		return times;
	}
}
