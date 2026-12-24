package com.urntt.version.client.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.version.VersionMod;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;

/**
 * All recipes in the order of 26.4.1's recipe book. {@code recipe_book.json} lists what 1.8.9's recipes make, for each of the
 * tabs, with what shares a place in a list of its own. Behind that come other mods' recipes, by their creative tab.
 */
final class RecipeCatalog {
	private static final String ORDER = "/assets/" + VersionMod.MOD_ID + "/recipe_book.json";
	private static final String FROM = " from ";

	/** The catalog of the recipes that the game had when it was made. */
	private static RecipeCatalog last;

	private final int recipeCount;
	private final Map<Tab, List<RecipeShelf>> shelves = new HashMap<>();

	private RecipeCatalog(final List<IRecipe> recipes) {
		this.recipeCount = recipes.size();
		Map<String, RecipeShelf> places = new HashMap<>();
		JsonObject order = readOrder();
		for (Tab tab : Tab.values()) {
			List<RecipeShelf> ofTab = new ArrayList<>();
			this.shelves.put(tab, ofTab);
			if (tab == Tab.ALL) {
				continue;
			}
			for (JsonElement entry : order.getAsJsonArray(tab.name().toLowerCase(Locale.ROOT))) {
				RecipeShelf shelf = new RecipeShelf();
				ofTab.add(shelf);
				for (JsonElement name : entry.isJsonArray() ? entry.getAsJsonArray() : only(entry)) {
					places.put(name.getAsString(), shelf);
				}
			}
		}
		Map<String, List<BookRecipe>> byPlace = new LinkedHashMap<>();
		for (IRecipe recipe : recipes) {
			BookRecipe shown = BookRecipe.of(recipe);
			if (shown != null) {
				byPlace.computeIfAbsent(place(shown, places), place -> new ArrayList<>()).add(shown);
			}
		}
		// First in the order within each place, then the rest.
		for (Tab tab : Tab.values()) {
			if (tab != Tab.ALL) {
				for (JsonElement entry : order.getAsJsonArray(tab.name().toLowerCase(Locale.ROOT))) {
					for (JsonElement name : entry.isJsonArray() ? entry.getAsJsonArray() : only(entry)) {
						List<BookRecipe> named = byPlace.remove(name.getAsString());
						if (named != null) {
							named.forEach(places.get(name.getAsString())::add);
						}
					}
				}
			}
		}
		for (List<BookRecipe> others : byPlace.values()) {
			RecipeShelf shelf = new RecipeShelf();
			others.forEach(shelf::add);
			this.shelves.get(Tab.of(others.get(0).result().getItem().getCreativeTab())).add(shelf);
		}
		for (Tab tab : Tab.values()) {
			if (tab != Tab.ALL) {
				this.shelves.get(Tab.ALL).addAll(this.shelves.get(tab));
			}
		}
	}

	static RecipeCatalog get() {
		List<IRecipe> recipes = CraftingManager.getInstance().getRecipeList();
		if (last == null || last.recipeCount != recipes.size()) {
			last = new RecipeCatalog(recipes);
		}
		return last;
	}

	private static JsonObject readOrder() {
		try (Reader reader = new InputStreamReader(RecipeCatalog.class.getResourceAsStream(ORDER), StandardCharsets.UTF_8)) {
			return new JsonParser().parse(reader).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static JsonArray only(final JsonElement entry) {
		JsonArray list = new JsonArray();
		list.add(entry);
		return list;
	}

	private static String name(final ItemStack stack) {
		String name = String.valueOf(Item.itemRegistry.getNameForObject(stack.getItem()));
		return name.startsWith("minecraft:") ? name.substring("minecraft:".length()) : name;
	}

	/** The name that the order has for a recipe: that of what it makes, and of what it takes if there are several of them. */
	private static String place(final BookRecipe recipe, final Map<String, RecipeShelf> places) {
		ItemStack result = recipe.result();
		String made = name(result) + (result.getMetadata() == 0 ? "" : "@" + result.getMetadata());
		for (int cell = 0; cell < recipe.cellCount(); cell++) {
			ItemStack taken = recipe.shown(cell, 0);
			if (taken != null && places.containsKey(made + FROM + name(taken))) {
				return made + FROM + name(taken);
			}
		}
		return made;
	}

	List<RecipeShelf> shelves(final Tab tab) {
		return this.shelves.get(tab);
	}

	enum Tab {
		ALL(new ItemStack(Items.compass), null),
		EQUIPMENT(new ItemStack(Items.iron_axe), new ItemStack(Items.golden_sword)),
		BUILDING(new ItemStack(Blocks.brick_block), null),
		MISC(new ItemStack(Items.lava_bucket), new ItemStack(Items.apple)),
		REDSTONE(new ItemStack(Items.redstone), null);

		private final ItemStack icon;
		private final ItemStack secondIcon;

		Tab(final ItemStack icon, final ItemStack secondIcon) {
			this.icon = Objects.requireNonNull(icon);
			this.secondIcon = secondIcon;
		}

		static Tab of(final CreativeTabs tab) {
			if (tab == CreativeTabs.tabTools || tab == CreativeTabs.tabCombat) {
				return EQUIPMENT;
			}
			return tab == CreativeTabs.tabBlock ? BUILDING : tab == CreativeTabs.tabRedstone ? REDSTONE : MISC;
		}

		ItemStack icon() {
			return this.icon;
		}

		/** What is drawn next to the icon, or null. */
		ItemStack secondIcon() {
			return this.secondIcon;
		}

		String titleKey() {
			return "screen.version.recipe_book.tab." + this.name().toLowerCase(Locale.ROOT);
		}
	}
}
