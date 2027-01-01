package com.urntt.version.recipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

/** What the recipes take and make, as the mod's lists of recipes name it. */
public final class Ingredients {
	private static final String VANILLA = "minecraft:";

	private Ingredients() {
	}

	/**
	 * Returns what fits into each cell of a recipe, with nothing for a cell that stays empty, or null for the recipes that
	 * depend on what is put in, such as those of fireworks.
	 */
	public static List<List<ItemStack>> of(final IRecipe recipe) {
		if (recipe.getRecipeOutput() == null) {
			return null;
		}
		List<?> ingredients;
		if (recipe instanceof ShapedRecipes) {
			ingredients = Arrays.asList(((ShapedRecipes) recipe).recipeItems);
		} else if (recipe instanceof ShapedOreRecipe) {
			ingredients = Arrays.asList(((ShapedOreRecipe) recipe).getInput());
		} else if (recipe instanceof ShapelessRecipes) {
			ingredients = ((ShapelessRecipes) recipe).recipeItems;
		} else if (recipe instanceof ShapelessOreRecipe) {
			ingredients = ((ShapelessOreRecipe) recipe).getInput();
		} else {
			return null;
		}
		List<List<ItemStack>> cells = new ArrayList<>();
		for (Object ingredient : ingredients) {
			cells.add(choices(ingredient));
		}
		return cells;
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

	/** The id of an item, without the game's own prefix. */
	public static String name(final Item item) {
		String name = String.valueOf(Item.itemRegistry.getNameForObject(item));
		return name.startsWith(VANILLA) ? name.substring(VANILLA.length()) : name;
	}

	/** What a recipe makes: the id of the item, and behind an {@code @} its kind, except for the first one. */
	public static String nameOfResult(final ItemStack result) {
		return name(result.getItem()) + (result.getMetadata() == 0 ? "" : "@" + result.getMetadata());
	}
}
