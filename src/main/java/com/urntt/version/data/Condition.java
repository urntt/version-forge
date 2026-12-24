package com.urntt.version.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;

/** What newer versions call a predicate ({@code LootItemCondition}), as far as 1.8.9 can know it. */
@FunctionalInterface
public interface Condition {
	Condition ALWAYS = situation -> true;

	boolean test(Situation situation);

	/**
	 * Reads one or several, all of which have to be met. As in newer versions, what has no type describes the entity itself.
	 *
	 * @throws JsonParseException if 1.8.9 cannot tell
	 */
	static Condition parse(final JsonElement json) {
		if (json == null) {
			return ALWAYS;
		}
		if (json.isJsonArray()) {
			List<Condition> all = Fields.list(json).stream().map(Condition::parse).collect(Collectors.toList());
			return situation -> all.stream().allMatch(condition -> condition.test(situation));
		}
		Fields fields = Fields.of(json);
		String field = fields.has("condition") ? "condition" : "type";
		JsonElement type = fields.take(field);
		Condition condition = type == null || !type.isJsonPrimitive() ? null : ofType(Fields.plain(type.getAsString()), fields);
		if (condition == null) {
			EntityTest entity = EntityTest.parse(json);
			return situation -> entity.test(situation.world, situation.origin, situation.self);
		}
		fields.end();
		return condition;
	}

	/** Null if it is no type of condition. */
	static Condition ofType(final String type, final Fields fields) {
		switch (type) {
			case "entity_properties":
				if (!fields.text("entity", "this").equals("this")) {
					throw new JsonParseException("1.8.9 only knows the entity itself");
				}
				EntityTest entity = EntityTest.parse(fields.take("predicate"));
				return situation -> entity.test(situation.world, situation.origin, situation.self);
			case "inverted":
				Condition term = parse(fields.need("term"));
				return situation -> !term.test(situation);
			case "all_of":
				return parse(fields.need("terms"));
			case "any_of":
				List<Condition> any = fields.list("terms").stream().map(Condition::parse).collect(Collectors.toList());
				return situation -> any.stream().anyMatch(condition -> condition.test(situation));
			case "random_chance":
				double chance = fields.need("chance").getAsDouble();
				return situation -> situation.world.rand.nextFloat() < chance;
			case "location_check":
				Vec3 offset = new Vec3(fields.number("offsetX", 0), fields.number("offsetY", 0), fields.number("offsetZ", 0));
				LocationTest location = LocationTest.parse(fields.take("predicate"));
				return situation -> location.test(situation.world, situation.origin.add(offset));
			case "match_tool":
				Predicate<ItemStack> tool = ItemTests.parse(fields.take("predicate"));
				return situation -> situation.tool != null && tool.test(situation.tool);
			case "match_block":
			case "block_state_property":
				JsonElement blocks = type.equals("match_block") ? fields.need("blocks") : fields.need("block");
				Predicate<IBlockState> block = LocationTest.parseBlock(blocks, fields.has("state") ? fields.take("state") : fields.take("properties"));
				return situation -> situation.block != null && block.test(situation.block);
			default:
				return null;
		}
	}
}
