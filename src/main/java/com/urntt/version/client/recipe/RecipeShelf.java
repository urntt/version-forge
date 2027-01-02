package com.urntt.version.client.recipe;

import java.util.ArrayList;
import java.util.List;

/** Recipes that share one place in {@link RecipeBook}, such as those of all kinds of planks. */
final class RecipeShelf {
	private final List<BookRecipe> recipes = new ArrayList<>();
	private List<BookRecipe> fitting = new ArrayList<>();
	private List<BookRecipe> craftable = new ArrayList<>();

	void add(final BookRecipe recipe) {
		this.recipes.add(recipe);
	}

	/** Finds out which of the recipes that the book has for the player fit into a grid, and for which of them there is enough. */
	void sort(final Supplies supplies, final int gridWidth, final int gridHeight) {
		this.fitting = new ArrayList<>();
		this.craftable = new ArrayList<>();
		for (BookRecipe recipe : this.recipes) {
			if (recipe.fits(gridWidth, gridHeight) && recipe.isListed()) {
				this.fitting.add(recipe);
				if (supplies.choose(recipe, 1) != null) {
					this.craftable.add(recipe);
				}
			}
		}
	}

	List<BookRecipe> fitting() {
		return this.fitting;
	}

	List<BookRecipe> craftable() {
		return this.craftable;
	}

	List<BookRecipe> uncraftable() {
		List<BookRecipe> uncraftable = new ArrayList<>(this.fitting);
		uncraftable.removeAll(this.craftable);
		return uncraftable;
	}
}
