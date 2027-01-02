package com.urntt.version.recipe;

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
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

/**
 * What makes players know a recipe. {@code recipe_unlocks.json} lists it for what 1.8.9 can make, as 26.4.1's advancements
 * have it. Any ingredient does for the recipes that it does not list, such as those of other mods.
 */
public final class Unlocks {
	private static final String LIST = "/assets/" + VersionMod.MOD_ID + "/recipe_unlocks.json";
	/** Behind the name of a recipe that makes the same as others before it. */
	private static final String FURTHER = "#";

	/** Those of the recipes that the game had when they were made, on either thread. */
	private static volatile Unlocks last;

	private final int recipeCount;
	private final Map<IRecipe, String> names = new IdentityHashMap<>();
	private final Map<String, IRecipe> byName = new TreeMap<>();
	private final Map<Item, Map<Integer, Set<String>>> byItem = new HashMap<>();
	private final Set<String> fromTheStart = new LinkedHashSet<>();
	private final Set<String> inWater = new LinkedHashSet<>();
	private final Set<String> withTenStacks = new LinkedHashSet<>();

	private Unlocks(final List<IRecipe> recipes) {
		this.recipeCount = recipes.size();
		Map<String, List<IRecipe>> byResult = new LinkedHashMap<>();
		for (IRecipe recipe : recipes) {
			if (Ingredients.of(recipe) != null) {
				byResult.computeIfAbsent(Ingredients.nameOfResult(recipe.getRecipeOutput()), result -> new ArrayList<>()).add(recipe);
			}
		}
		JsonObject list = read();
		Map<String, List<ItemStack>> listed = new HashMap<>();
		list.getAsJsonObject("with").entrySet().forEach(entry -> {
			ItemStack item = item(entry.getKey());
			entry.getValue().getAsJsonArray().forEach(result -> listed.computeIfAbsent(result.getAsString(), name -> new ArrayList<>()).add(item));
		});
		Map<Set<String>, JsonArray> others = new IdentityHashMap<>();
		others.put(this.fromTheStart, list.getAsJsonArray("from_the_start"));
		others.put(this.inWater, list.getAsJsonArray("in_water"));
		others.put(this.withTenStacks, list.getAsJsonArray("with_ten_stacks"));
		byResult.forEach((result, makers) -> {
			int count = 0;
			for (int i = 0; i < makers.size(); i++) {
				IRecipe maker = makers.get(i);
				String name = makers.subList(0, i).stream().filter(earlier -> isSameWithAnyCoal(earlier, maker)).findFirst().map(this.names::get)
						.orElse(null);
				if (name == null) {
					count++;
					name = result + (count == 1 ? "" : FURTHER + count);
					this.byName.put(name, maker);
				}
				this.names.put(maker, name);
				boolean isElsewhere = false;
				for (Map.Entry<Set<String>, JsonArray> other : others.entrySet()) {
					for (JsonElement listedResult : other.getValue()) {
						if (listedResult.getAsString().equals(result)) {
							other.getKey().add(name);
							isElsewhere = true;
						}
					}
				}
				if (!isElsewhere) {
					this.add(name, listed.getOrDefault(result, Collections.emptyList()), makers.get(i), makers);
				}
			}
		});
	}

	private void add(final String name, final List<ItemStack> listed, final IRecipe recipe, final List<IRecipe> makers) {
		Set<ItemStack> ingredients = ingredients(recipe);
		List<ItemStack> with = new ArrayList<>(listed);
		// The list does not tell which of the recipes an item belongs to.
		with.removeIf(item -> !isAmong(item, ingredients) && makers.stream().anyMatch(maker -> isAmong(item, ingredients(maker))));
		for (ItemStack item : with.isEmpty() ? ingredients : with) {
			this.byItem.computeIfAbsent(item.getItem(), key -> new HashMap<>()).computeIfAbsent(item.getMetadata(), key -> new LinkedHashSet<>()).add(name);
		}
	}

	/** 1.8.9 has two recipes, one with coal and one with charcoal, where 26.4.1 has one for both. */
	private static boolean isSameWithAnyCoal(final IRecipe one, final IRecipe other) {
		List<List<ItemStack>> cells = Ingredients.of(one);
		List<List<ItemStack>> others = Ingredients.of(other);
		boolean hasCoal = false;
		for (int i = 0; i < cells.size() && cells.size() == others.size(); i++) {
			if (isCoal(cells.get(i)) && isCoal(others.get(i))) {
				hasCoal = true;
			} else if (!isSame(cells.get(i), others.get(i))) {
				return false;
			}
		}
		return hasCoal && cells.size() == others.size();
	}

	private static boolean isCoal(final List<ItemStack> cell) {
		return cell.size() == 1 && cell.get(0) != null && cell.get(0).getItem() == Items.coal;
	}

	private static boolean isSame(final List<ItemStack> cell, final List<ItemStack> other) {
		if (cell.size() != other.size()) {
			return false;
		}
		for (int i = 0; i < cell.size(); i++) {
			if (!ItemStack.areItemStacksEqual(cell.get(i), other.get(i))) {
				return false;
			}
		}
		return true;
	}

	private static Set<ItemStack> ingredients(final IRecipe recipe) {
		Set<ItemStack> ingredients = Collections.newSetFromMap(new IdentityHashMap<>());
		Ingredients.of(recipe).forEach(ingredients::addAll);
		return ingredients;
	}

	private static boolean isAmong(final ItemStack item, final Set<ItemStack> ingredients) {
		return ingredients.stream().anyMatch(ingredient -> overlap(item, ingredient));
	}

	private static boolean overlap(final ItemStack one, final ItemStack other) {
		return one.getItem() == other.getItem() && (one.getMetadata() == other.getMetadata()
				|| one.getMetadata() == OreDictionary.WILDCARD_VALUE || other.getMetadata() == OreDictionary.WILDCARD_VALUE);
	}

	/** Reads the id of an item, with its kind behind an {@code @} if only that one counts. */
	private static ItemStack item(final String name) {
		int split = name.indexOf('@');
		Item item = Item.getByNameOrId(split < 0 ? name : name.substring(0, split));
		if (item == null) {
			throw new IllegalStateException("There is no " + name);
		}
		return new ItemStack(item, 1, split < 0 ? OreDictionary.WILDCARD_VALUE : Integer.parseInt(name.substring(split + 1)));
	}

	private static JsonObject read() {
		try (Reader reader = new InputStreamReader(Unlocks.class.getResourceAsStream(LIST), StandardCharsets.UTF_8)) {
			return new JsonParser().parse(reader).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	public static Unlocks get() {
		List<IRecipe> recipes = CraftingManager.getInstance().getRecipeList();
		Unlocks unlocks = last;
		if (unlocks == null || unlocks.recipeCount != recipes.size()) {
			unlocks = new Unlocks(recipes);
			last = unlocks;
		}
		return unlocks;
	}

	/** Returns null for a recipe that nobody has to know. */
	public String name(final IRecipe recipe) {
		return this.names.get(recipe);
	}

	/** Returns null if there is none with this name. */
	public IRecipe recipe(final String name) {
		return this.byName.get(name);
	}

	/** The names of all recipes that players can learn. */
	public Set<String> allNames() {
		return Collections.unmodifiableSet(this.byName.keySet());
	}

	/** Whether a message tells players that they have learned this recipe. Everyone has those from the start. */
	boolean isNews(final String name) {
		return !this.fromTheStart.contains(name);
	}

	/** The recipe of what is in a crafting grid, or null if nobody has to know it, or there is none, as for repairs. */
	public IRecipe find(final InventoryCrafting grid, final World world) {
		for (IRecipe recipe : CraftingManager.getInstance().getRecipeList()) {
			if (recipe.matches(grid, world)) {
				return this.names.containsKey(recipe) ? recipe : null;
			}
		}
		return null;
	}

	/** The names of the recipes that players know once they have {@code stack}. */
	Collection<String> with(final ItemStack stack) {
		Map<Integer, Set<String>> ofItem = this.byItem.getOrDefault(stack.getItem(), Collections.emptyMap());
		Set<String> found = new HashSet<>(ofItem.getOrDefault(stack.getMetadata(), Collections.emptySet()));
		found.addAll(ofItem.getOrDefault(OreDictionary.WILDCARD_VALUE, Collections.emptySet()));
		return found;
	}

	Collection<String> fromTheStart() {
		return this.fromTheStart;
	}

	Collection<String> inWater() {
		return this.inWater;
	}

	Collection<String> withTenStacks() {
		return this.withTenStacks;
	}
}
