package com.urntt.version.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.ResourceLocation;

/** Reads what a data pack says about blocks, with the names that 1.8.9 has for them. */
final class BlockTests {
	private BlockTests() {
	}

	/** @throws JsonParseException if 1.8.9 has no such block; no groups are known */
	static Predicate<Block> parse(final JsonElement names) {
		if (names == null) {
			return block -> true;
		}
		Set<Block> blocks = new HashSet<>();
		for (String name : Fields.names(names)) {
			ResourceLocation id = new ResourceLocation(name);
			if (!Block.blockRegistry.containsKey(id)) {
				throw new JsonParseException("1.8.9 has no block " + name);
			}
			blocks.add(Block.blockRegistry.getObject(id));
		}
		return blocks::contains;
	}

	/** Reads values of properties, of which numbers may be ranges. What a block does not have is not met. */
	static Predicate<IBlockState> parseState(final JsonElement properties) {
		if (properties == null) {
			return state -> true;
		}
		Map<String, Predicate<Comparable<?>>> wanted = new HashMap<>();
		Fields fields = Fields.of(properties);
		for (String name : fields.names()) {
			JsonElement value = fields.take(name);
			if (value.isJsonPrimitive()) {
				String text = value.getAsString();
				wanted.put(name, found -> found.toString().toLowerCase(Locale.ROOT).equals(text));
			} else {
				Range range = Range.parse(value);
				wanted.put(name, found -> found instanceof Integer && range.contains((Integer) found));
			}
		}
		return state -> {
			int met = 0;
			for (Map.Entry<IProperty, Comparable> property : state.getProperties().entrySet()) {
				Predicate<Comparable<?>> value = wanted.get(property.getKey().getName());
				if (value != null) {
					if (!value.test(property.getValue())) {
						return false;
					}
					met++;
				}
			}
			return met == wanted.size();
		};
	}
}
