package com.urntt.version.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/**
 * Reads what a data pack says about an item, with the names that 1.8.9 has for them. {@code data} is the number of 1.8.9's
 * variants, such as the kinds of wood, which data packs could give until 1.12.
 */
public final class ItemTests {
	private ItemTests() {
	}

	/** @throws JsonParseException if 1.8.9 has no such item; no groups are known */
	public static Item item(final String name) {
		Item item = Item.itemRegistry.getObject(new ResourceLocation(name));
		if (item == null) {
			throw new JsonParseException("1.8.9 has no item " + name);
		}
		return item;
	}

	/** Reads an item that is shown or given: {@code id}, {@code count}, and {@code data}. */
	public static ItemStack stack(final JsonElement json) {
		if (json.isJsonPrimitive()) {
			return new ItemStack(item(json.getAsString()));
		}
		Fields fields = Fields.of(json);
		ItemStack stack = new ItemStack(item(fields.has("item") ? fields.text("item", null) : fields.need("id").getAsString()),
				fields.number("count", 1), fields.number("data", 0));
		fields.end();
		return stack;
	}

	/** What the stacks have to be that this is about, which are never null. */
	public static Predicate<ItemStack> parse(final JsonElement json) {
		if (json == null) {
			return stack -> true;
		}
		Fields fields = Fields.of(json);
		Predicate<ItemStack> test = stack -> true;
		JsonElement names = fields.has("items") ? fields.take("items") : fields.take("item");
		if (names != null) {
			Set<Item> items = new HashSet<>();
			Fields.names(names).forEach(name -> items.add(item(name)));
			test = test.and(stack -> items.contains(stack.getItem()));
		}
		if (fields.has("data")) {
			int data = fields.number("data", 0);
			test = test.and(stack -> stack.getMetadata() == data);
		}
		Range count = Range.parse(fields.take("count"));
		test = test.and(stack -> count.contains(stack.stackSize));
		if (fields.has("predicates")) {
			Fields more = Fields.of(fields.take("predicates"));
			for (String kind : new String[] {"enchantments", "stored_enchantments"}) {
				for (JsonElement enchantment : more.list(kind)) {
					test = test.and(enchantment(enchantment));
				}
			}
			if (more.has("damage")) {
				Fields damage = Fields.of(more.take("damage"));
				Range left = Range.parse(damage.take("durability"));
				Range done = Range.parse(damage.take("damage"));
				damage.end();
				test = test.and(stack -> stack.isItemStackDamageable() && done.contains(stack.getItemDamage())
						&& left.contains(stack.getMaxDamage() - stack.getItemDamage()));
			}
			more.end();
		}
		fields.end();
		return test;
	}

	/** Any of the enchantments at one of the levels, or any at all. */
	private static Predicate<ItemStack> enchantment(final JsonElement json) {
		Fields fields = Fields.of(json);
		Range levels = Range.parse(fields.take("levels"));
		List<Integer> ids = new ArrayList<>();
		if (fields.has("enchantments")) {
			for (String name : Fields.names(fields.take("enchantments"))) {
				Enchantment enchantment = Enchantment.getEnchantmentByLocation(name);
				if (enchantment == null) {
					throw new JsonParseException("1.8.9 has no enchantment " + name);
				}
				ids.add(enchantment.effectId);
			}
		}
		fields.end();
		return stack -> {
			for (Map.Entry<Integer, Integer> found : EnchantmentHelper.getEnchantments(stack).entrySet()) {
				if ((ids.isEmpty() || ids.contains(found.getKey())) && levels.contains(found.getValue())) {
					return true;
				}
			}
			return false;
		};
	}
}
