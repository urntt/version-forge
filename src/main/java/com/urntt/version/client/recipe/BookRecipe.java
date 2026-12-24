package com.urntt.version.client.recipe;

import com.urntt.version.mixin.client.recipe.ShapedOreRecipeAccessor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

/** A recipe that {@link RecipeBook} can show: what it takes, where that goes, and what comes out. */
final class BookRecipe {
	private final IRecipe recipe;
	private final boolean isShaped;
	private final int width;
	private final int height;
	/** What fits into each cell, row by row, with nothing for a cell that stays empty. */
	private final List<List<ItemStack>> cells;
	/** What to show in each cell, in turns. */
	private final List<List<ItemStack>> shown;

	private BookRecipe(final IRecipe recipe, final boolean isShaped, final int width, final int height, final List<?> ingredients) {
		this.recipe = recipe;
		this.isShaped = isShaped;
		this.width = width;
		this.height = height;
		this.cells = new ArrayList<>();
		this.shown = new ArrayList<>();
		for (Object ingredient : ingredients) {
			List<ItemStack> choices = choices(ingredient);
			this.cells.add(choices);
			this.shown.add(kinds(choices));
		}
	}

	/** Returns null for the recipes that depend on what is put in, such as those of fireworks. The newer book has none of them. */
	static BookRecipe of(final IRecipe recipe) {
		if (recipe.getRecipeOutput() == null) {
			return null;
		}
		if (recipe instanceof ShapedRecipes) {
			ShapedRecipes shaped = (ShapedRecipes) recipe;
			return new BookRecipe(recipe, true, shaped.recipeWidth, shaped.recipeHeight, Arrays.asList(shaped.recipeItems));
		}
		if (recipe instanceof ShapedOreRecipe) {
			ShapedOreRecipeAccessor size = (ShapedOreRecipeAccessor) recipe;
			return new BookRecipe(recipe, true, size.version$getWidth(), size.version$getHeight(),
					Arrays.asList(((ShapedOreRecipe) recipe).getInput()));
		}
		if (recipe instanceof ShapelessRecipes) {
			return new BookRecipe(recipe, false, 0, 0, ((ShapelessRecipes) recipe).recipeItems);
		}
		if (recipe instanceof ShapelessOreRecipe) {
			return new BookRecipe(recipe, false, 0, 0, ((ShapelessOreRecipe) recipe).getInput());
		}
		return null;
	}

	/** An ingredient is an item, a list of items from Forge's ore dictionary, or nothing. */
	private static List<ItemStack> choices(final Object ingredient) {
		if (ingredient instanceof ItemStack) {
			return Collections.singletonList((ItemStack) ingredient);
		}
		List<ItemStack> choices = new ArrayList<>();
		if (ingredient instanceof List) {
			for (Object choice : (List<?>) ingredient) {
				choices.add((ItemStack) choice);
			}
		}
		return choices;
	}

	/** Replaces what stands for all kinds of an item with these kinds. */
	private static List<ItemStack> kinds(final List<ItemStack> choices) {
		List<ItemStack> kinds = new ArrayList<>();
		for (ItemStack choice : choices) {
			if (choice.getMetadata() == OreDictionary.WILDCARD_VALUE && choice.getHasSubtypes()) {
				choice.getItem().getSubItems(choice.getItem(), choice.getItem().getCreativeTab(), kinds);
			} else {
				ItemStack kind = choice.copy();
				kind.stackSize = 1;
				if (kind.getMetadata() == OreDictionary.WILDCARD_VALUE) {
					kind.setItemDamage(0);
				}
				kinds.add(kind);
			}
		}
		return kinds;
	}

	ItemStack result() {
		return this.recipe.getRecipeOutput();
	}

	int cellCount() {
		return this.cells.size();
	}

	boolean isEmpty(final int cell) {
		return this.cells.get(cell).isEmpty();
	}

	boolean accepts(final int cell, final ItemStack stack) {
		for (ItemStack choice : this.cells.get(cell)) {
			if (OreDictionary.itemMatches(choice, stack, false)) {
				return true;
			}
		}
		return false;
	}

	/** What to show in a cell at a time that counts up, or null. */
	ItemStack shown(final int cell, final int time) {
		List<ItemStack> kinds = this.shown.get(cell);
		return kinds.isEmpty() ? null : kinds.get(time % kinds.size());
	}

	boolean fits(final int gridWidth, final int gridHeight) {
		return this.isShaped ? this.width <= gridWidth && this.height <= gridHeight : this.cellCount() <= gridWidth * gridHeight;
	}

	boolean matches(final InventoryCrafting grid, final World world) {
		return this.recipe.matches(grid, world);
	}

	/** Which slot of a grid a cell belongs to. Shapes that take up less than half of the grid go to its middle. */
	int slot(final int cell, final int gridWidth, final int gridHeight) {
		if (!this.isShaped) {
			return cell;
		}
		int left = 2 * this.width < gridWidth ? (gridWidth - this.width) / 2 : 0;
		int top = 2 * this.height < gridHeight ? (gridHeight - this.height) / 2 : 0;
		return (top + cell / this.width) * gridWidth + left + cell % this.width;
	}
}
