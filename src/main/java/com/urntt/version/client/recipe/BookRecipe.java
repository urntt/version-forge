package com.urntt.version.client.recipe;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.mixin.client.recipe.ShapedOreRecipeAccessor;
import com.urntt.version.recipe.Ingredients;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;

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

	private BookRecipe(final IRecipe recipe, final boolean isShaped, final int width, final int height, final List<List<ItemStack>> cells) {
		this.recipe = recipe;
		this.isShaped = isShaped;
		this.width = width;
		this.height = height;
		this.cells = cells;
		this.shown = new ArrayList<>();
		for (List<ItemStack> choices : cells) {
			this.shown.add(kinds(choices));
		}
	}

	/** Returns null for the recipes that depend on what is put in, such as those of fireworks. The newer book has none of them. */
	static BookRecipe of(final IRecipe recipe) {
		List<List<ItemStack>> cells = Ingredients.of(recipe);
		if (cells == null) {
			return null;
		}
		if (recipe instanceof ShapedRecipes) {
			ShapedRecipes shaped = (ShapedRecipes) recipe;
			return new BookRecipe(recipe, true, shaped.recipeWidth, shaped.recipeHeight, cells);
		}
		if (recipe instanceof ShapedOreRecipe) {
			ShapedOreRecipeAccessor size = (ShapedOreRecipeAccessor) recipe;
			return new BookRecipe(recipe, true, size.version$getWidth(), size.version$getHeight(), cells);
		}
		return new BookRecipe(recipe, false, 0, 0, cells);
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

	/** Whether the book has it for this player. */
	boolean isListed() {
		return ClientProxy.ownRecipes().lists(this.recipe);
	}

	/** Whether the player has learned it since they last saw it in the book. */
	boolean isNew() {
		return ClientProxy.ownRecipes().isNew(this.recipe);
	}

	static void onSeen(final Collection<BookRecipe> recipes) {
		ClientProxy.ownRecipes().onSeen(recipes.stream().map(recipe -> recipe.recipe).collect(Collectors.toList()));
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
