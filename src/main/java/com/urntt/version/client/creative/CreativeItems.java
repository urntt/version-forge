package com.urntt.version.client.creative;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.urntt.version.enchantment.NewerEnchantment;
import com.urntt.version.potion.PotionItems;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.ModelLoader;

/**
 * What {@linkplain CreativeCategory 26.4.1's pages} hold of the items that are there, in 26.4.1's order. Items are named as
 * {@code wool:14}, with what {@code getMetadata} tells unless it is 0, and with a namespace unless it is vanilla's.
 */
public final class CreativeItems {
	private static final String FILE = "/assets/version/creative_tabs.json";
	private static final String VANILLA = "minecraft";
	/** Where the list has the books of all enchantments. */
	private static final String BOOKS = "enchanted_book";
	private static final int SPLASH = 16384;
	private static final Map<String, List<String>> LISTS = read();

	private final Map<CreativeCategory, List<ItemStack>> items = new EnumMap<>(CreativeCategory.class);
	private final Map<String, Set<CreativeCategory>> places = new HashMap<>();
	private final List<ItemStack> searched = new ArrayList<>();
	private final Set<String> searchedKeys = new HashSet<>();

	/** Farmland is only on the newer pages. 1.8.9 has a model of the item, but does not use it. */
	public static void registerModels() {
		ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(Blocks.farmland), 0, new ModelResourceLocation("farmland", "inventory"));
	}

	/** Looks at all items there are. */
	CreativeItems(final Collection<CreativeCategory> categories, final Collection<CreativeTabs> otherTabs) {
		Map<String, List<ItemStack>> known = new LinkedHashMap<>();
		Map<String, CreativeTabs> older = new HashMap<>();
		for (Item item : Item.itemRegistry) {
			for (CreativeTabs tab : item.getCreativeTabs()) {
				if (tab != null && !otherTabs.contains(tab)) {
					List<ItemStack> stacks = new ArrayList<>();
					item.getSubItems(item, tab, stacks);
					stacks.forEach(stack -> known.computeIfAbsent(name(stack), name -> new ArrayList<>()).add(stack));
					stacks.forEach(stack -> older.putIfAbsent(name(stack), tab));
				}
			}
		}
		LISTS.values().forEach(older.keySet()::removeAll);
		for (CreativeCategory category : categories) {
			for (String name : LISTS.getOrDefault(category.id(), new ArrayList<>())) {
				if (name.equals(BOOKS)) {
					this.addBooks(category);
				} else if (known.containsKey(name)) {
					known.get(name).forEach(stack -> this.add(category, stack));
				} else {
					ItemStack hidden = hidden(name);
					if (hidden != null) {
						this.add(category, hidden);
					}
				}
			}
			known.forEach((name, stacks) -> {
				if (older.containsKey(name) && category.replaces(older.get(name))) {
					stacks.forEach(stack -> this.add(category, stack));
				}
			});
		}
		for (Item item : Item.itemRegistry) {
			if (Arrays.stream(item.getCreativeTabs()).anyMatch(tab -> tab != null && otherTabs.contains(tab))) {
				List<ItemStack> stacks = new ArrayList<>();
				item.getSubItems(item, null, stacks);
				stacks.forEach(this::addToSearch);
			}
		}
	}

	private static Map<String, List<String>> read() {
		try (InputStream file = CreativeItems.class.getResourceAsStream(FILE);
				Reader reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
			return new Gson().fromJson(reader, new TypeToken<Map<String, List<String>>>() { }.getType());
		} catch (IOException e) {
			throw new IllegalStateException("Could not read " + FILE, e);
		}
	}

	/** The names in the list of {@code category}. */
	static List<String> list(final CreativeCategory category) {
		return LISTS.getOrDefault(category.id(), new ArrayList<>());
	}

	/** What {@code category} shows. */
	List<ItemStack> of(final CreativeCategory category) {
		return this.items.getOrDefault(category, new ArrayList<>());
	}

	/** What the search goes through, each item once. */
	List<ItemStack> searched() {
		return this.searched;
	}

	/** Where {@code stack} is, no matter how many there are of it. */
	Set<CreativeCategory> placesOf(final ItemStack stack) {
		return this.places.getOrDefault(key(stack), new HashSet<>());
	}

	private void add(final CreativeCategory category, final ItemStack stack) {
		this.items.computeIfAbsent(category, key -> new ArrayList<>()).add(stack);
		this.addPlace(category, stack);
	}

	private void addPlace(final CreativeCategory category, final ItemStack stack) {
		this.places.computeIfAbsent(key(stack), key -> new TreeSet<>()).add(category);
		this.addToSearch(stack);
	}

	private void addToSearch(final ItemStack stack) {
		if (this.searchedKeys.add(key(stack))) {
			this.searched.add(stack);
		}
	}

	/** The books of the greatest levels, and for the search those of all levels, in the order of the enchantments' names. */
	private void addBooks(final CreativeCategory category) {
		Map<Integer, String> names = new HashMap<>();
		for (ResourceLocation name : Enchantment.func_181077_c()) {
			names.put(Enchantment.getEnchantmentByLocation(name.toString()).effectId, name.getResourcePath());
		}
		List<Enchantment> enchantments = new ArrayList<>(Arrays.asList(NewerEnchantment.forCreative(Enchantment.enchantmentsBookList)));
		enchantments.removeIf(enchantment -> enchantment == null || enchantment.type == null);
		enchantments.sort(Comparator.comparing(enchantment -> names.getOrDefault(enchantment.effectId, "")));
		for (Enchantment enchantment : enchantments) {
			this.items.computeIfAbsent(category, key -> new ArrayList<>())
					.add(Items.enchanted_book.getEnchantedItemStack(new EnchantmentData(enchantment, enchantment.getMaxLevel())));
			List<ItemStack> levels = new ArrayList<>();
			Items.enchanted_book.getAll(enchantment, levels);
			levels.forEach(book -> this.addPlace(category, book));
		}
	}

	/** An item that vanilla has, but not in the creative inventory. */
	private static ItemStack hidden(final String name) {
		ItemStack stack = stack(name);
		return stack != null && Arrays.stream(stack.getItem().getCreativeTabs()).allMatch(tab -> tab == null) ? stack : null;
	}

	/** The item that {@code name} means, or {@code null}. */
	static ItemStack stack(final String name) {
		int colon = name.lastIndexOf(':');
		boolean hasDamage = colon >= 0 && colon < name.length() - 1 && Character.isDigit(name.charAt(colon + 1));
		Item item = Item.getByNameOrId(hasDamage ? name.substring(0, colon) : name);
		return item == null ? null : new ItemStack(item, 1, hasDamage ? Integer.parseInt(name.substring(colon + 1)) : 0);
	}

	static String name(final ItemStack stack) {
		int damage = stack.getMetadata();
		String name;
		if (PotionItems.isLingering(stack)) {
			name = "lingering_potion";
		} else if (PotionItems.isTipped(stack)) {
			name = "tipped_arrow";
			damage = stack.getTagCompound().getInteger(PotionItems.TIP) | SPLASH;
		} else {
			ResourceLocation id = Item.itemRegistry.getNameForObject(stack.getItem());
			name = id.getResourceDomain().equals(VANILLA) ? id.getResourcePath() : id.toString();
		}
		return damage == 0 ? name : name + ":" + damage;
	}

	private static String key(final ItemStack stack) {
		return name(stack) + (stack.hasTagCompound() ? stack.getTagCompound().toString() : "");
	}
}
