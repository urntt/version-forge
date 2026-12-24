package com.urntt.version.advancement;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.urntt.version.data.Condition;
import com.urntt.version.data.DamageTest;
import com.urntt.version.data.DistanceTest;
import com.urntt.version.data.EntityTest;
import com.urntt.version.data.Fields;
import com.urntt.version.data.ItemTests;
import com.urntt.version.data.LocationTest;
import com.urntt.version.data.PotionNames;
import com.urntt.version.data.Range;
import com.urntt.version.data.Situation;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

/**
 * Something that happens to players and can count for an advancement, under 26.4.1's names. Those that 1.8.9 has nothing
 * for are missing.
 *
 * @param <T> what has happened
 */
public final class Trigger<T> {
	private static final Map<String, Trigger<?>> ALL = new HashMap<>();

	/** Never happens; only commands grant it. */
	static final Trigger<Void> IMPOSSIBLE = new Trigger<>("impossible", fields -> always());
	static final Trigger<Void> TICK = new Trigger<>("tick", fields -> always());
	/** Once per second. */
	static final Trigger<Void> LOCATION = new Trigger<>("location", fields -> always());
	public static final Trigger<Void> SLEPT_IN_BED = new Trigger<>("slept_in_bed", fields -> always());
	public static final Trigger<Void> STARTED_RIDING = new Trigger<>("started_riding", fields -> always());
	/** What is new in a slot. */
	public static final Trigger<ItemStack> INVENTORY_CHANGED = new Trigger<>("inventory_changed", Trigger::parseInventory);
	static final Trigger<Hit> PLAYER_KILLED_ENTITY = new Trigger<>("player_killed_entity", Trigger::parseKill);
	static final Trigger<Hit> ENTITY_KILLED_PLAYER = new Trigger<>("entity_killed_player", Trigger::parseKill);
	public static final Trigger<Hit> PLAYER_HURT_ENTITY = new Trigger<>("player_hurt_entity", Trigger::parseHurt);
	public static final Trigger<Hit> ENTITY_HURT_PLAYER = new Trigger<>("entity_hurt_player", Trigger::parseHurt);
	static final Trigger<IBlockState> ENTER_BLOCK = new Trigger<>("enter_block", Trigger::parseBlock);
	public static final Trigger<Enchanting> ENCHANTED_ITEM = new Trigger<>("enchanted_item", Trigger::parseEnchanting);
	public static final Trigger<ItemStack> FILLED_BUCKET = new Trigger<>("filled_bucket", Trigger::parseItem);
	public static final Trigger<ItemStack> BREWED_POTION = new Trigger<>("brewed_potion", Trigger::parsePotion);
	/** The number of levels. */
	public static final Trigger<Integer> CONSTRUCT_BEACON = new Trigger<>("construct_beacon", Trigger::parseBeacon);
	/** The horizontal distance to the stronghold. */
	public static final Trigger<Double> USED_ENDER_EYE = new Trigger<>("used_ender_eye", Trigger::parseEnderEye);
	public static final Trigger<Entity> SUMMONED_ENTITY = new Trigger<>("summoned_entity", Trigger::parseEntity);
	public static final Trigger<Entity> TAME_ANIMAL = new Trigger<>("tame_animal", Trigger::parseEntity);
	public static final Trigger<Breeding> BRED_ANIMALS = new Trigger<>("bred_animals", Trigger::parseBreeding);
	/** The zombie as the parent, the villager as the child. */
	public static final Trigger<Breeding> CURED_ZOMBIE_VILLAGER = new Trigger<>("cured_zombie_villager", Trigger::parseCure);
	public static final Trigger<EntityUse> VILLAGER_TRADE = new Trigger<>("villager_trade", fields -> parseUse(fields, "villager"));
	public static final Trigger<EntityUse> PLAYER_INTERACTED_WITH_ENTITY = new Trigger<>("player_interacted_with_entity",
			fields -> parseUse(fields, "entity"));
	/** What was hooked, and what was caught. */
	public static final Trigger<EntityUse> FISHING_ROD_HOOKED = new Trigger<>("fishing_rod_hooked", Trigger::parseFishing);
	static final Trigger<ItemStack> CONSUME_ITEM = new Trigger<>("consume_item", Trigger::parseItem);
	static final Trigger<ItemStack> USING_ITEM = new Trigger<>("using_item", Trigger::parseItem);
	public static final Trigger<Void> EFFECTS_CHANGED = new Trigger<>("effects_changed", Trigger::parseEffects);
	static final Trigger<BlockUse> PLACED_BLOCK = new Trigger<>("placed_block", Trigger::parseBlockUse);
	public static final Trigger<BlockUse> ITEM_USED_ON_BLOCK = new Trigger<>("item_used_on_block", Trigger::parseBlockUse);
	public static final Trigger<BlockUse> DEFAULT_BLOCK_USE = new Trigger<>("default_block_use", Trigger::parseBlockUse);
	public static final Trigger<BlockUse> ANY_BLOCK_USE = new Trigger<>("any_block_use", Trigger::parseBlockUse);
	static final Trigger<DimensionChange> CHANGED_DIMENSION = new Trigger<>("changed_dimension", Trigger::parseDimensions);
	static final Trigger<Travel> NETHER_TRAVEL = new Trigger<>("nether_travel", Trigger::parseTravel);
	static final Trigger<Travel> FALL_FROM_HEIGHT = new Trigger<>("fall_from_height", Trigger::parseTravel);
	static final Trigger<Travel> LEVITATION = new Trigger<>("levitation", Trigger::parseLevitation);

	private final Function<Fields, Test<T>> parser;

	/** Makes one that data packs can use. Other mods may add theirs before the server starts. */
	public Trigger(final String name, final Function<Fields, Test<T>> parser) {
		this.parser = parser;
		ALL.put(name, this);
	}

	/** Reads what has to happen: a trigger and its conditions, one of which every trigger has. */
	static Criterion<?> parse(final JsonElement json) {
		Fields fields = Fields.of(json);
		String name = Fields.plain(fields.need("trigger").getAsString());
		JsonElement conditions = fields.take("conditions");
		fields.end();
		Trigger<?> trigger = ALL.get(name);
		if (trigger == null) {
			throw new JsonParseException("1.8.9 has nothing for " + name);
		}
		return trigger.with(Fields.of(conditions == null ? new JsonObject() : conditions));
	}

	private Criterion<T> with(final Fields conditions) {
		Condition player = Condition.parse(conditions.take("player"));
		Test<T> test = this.parser.apply(conditions);
		conditions.end();
		return new Criterion<>(this, player, test);
	}

	/** Lets it count for whatever {@code player} works on. */
	public void fire(final EntityPlayer player, final T what) {
		if (player instanceof EntityPlayerMP) {
			Advancements.fire((EntityPlayerMP) player, this, what);
		}
	}

	private static <T> Test<T> always() {
		return (player, what) -> true;
	}

	private static Predicate<Situation> condition(final Fields fields, final String name) {
		return Condition.parse(fields.take(name))::test;
	}

	/** Several items may be in different slots; a single one has to be the new one. */
	private static Test<ItemStack> parseInventory(final Fields fields) {
		Fields slots = fields.has("slots") ? Fields.of(fields.take("slots")) : null;
		Range occupied = slots == null ? Range.ANY : Range.parse(slots.take("occupied"));
		Range full = slots == null ? Range.ANY : Range.parse(slots.take("full"));
		Range empty = slots == null ? Range.ANY : Range.parse(slots.take("empty"));
		if (slots != null) {
			slots.end();
		}
		List<Predicate<ItemStack>> items = new ArrayList<>();
		fields.list("items").forEach(item -> items.add(ItemTests.parse(item)));
		return (player, changed) -> {
			int occupiedSlots = 0;
			int fullSlots = 0;
			List<Predicate<ItemStack>> missing = new ArrayList<>(items);
			for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
				ItemStack stack = player.inventory.getStackInSlot(slot);
				if (stack != null) {
					occupiedSlots++;
					fullSlots += stack.stackSize >= stack.getMaxStackSize() ? 1 : 0;
					missing.removeIf(item -> item.test(stack));
				}
			}
			return occupied.contains(occupiedSlots) && full.contains(fullSlots)
					&& empty.contains(player.inventory.getSizeInventory() - occupiedSlots)
					&& (items.size() == 1 ? changed != null && items.get(0).test(changed) : missing.isEmpty());
		};
	}

	private static Test<Hit> parseKill(final Fields fields) {
		Predicate<Situation> entity = condition(fields, "entity");
		DamageTest.SourceTest blow = DamageTest.parseSource(fields.take("killing_blow"));
		return (player, hit) -> entity.test(Situation.about(hit.other, player)) && blow.test(player, hit.source);
	}

	private static Test<Hit> parseHurt(final Fields fields) {
		Predicate<Situation> entity = condition(fields, "entity");
		DamageTest damage = DamageTest.parse(fields.take("damage"));
		return (player, hit) -> entity.test(Situation.about(hit.other, player)) && damage.test(player, hit.source, hit.amount, hit.isBlocked);
	}

	private static Test<IBlockState> parseBlock(final Fields fields) {
		Predicate<IBlockState> block = LocationTest.parseBlock(fields.has("blocks") ? fields.take("blocks") : fields.take("block"),
				fields.take("state"));
		return (player, state) -> block.test(state);
	}

	private static Test<ItemStack> parseItem(final Fields fields) {
		Predicate<ItemStack> item = ItemTests.parse(fields.take("item"));
		return (player, stack) -> item.test(stack);
	}

	private static Test<ItemStack> parsePotion(final Fields fields) {
		if (!fields.has("potion")) {
			return always();
		}
		String potion = Fields.plain(fields.text("potion", null));
		PotionNames.check(potion);
		return (player, stack) -> PotionNames.of(stack.getMetadata()).equals(potion);
	}

	private static Test<Enchanting> parseEnchanting(final Fields fields) {
		Predicate<ItemStack> item = ItemTests.parse(fields.take("item"));
		Range levels = Range.parse(fields.take("levels"));
		return (player, enchanting) -> item.test(enchanting.item) && levels.contains(enchanting.levels);
	}

	private static Test<Integer> parseBeacon(final Fields fields) {
		Range level = Range.parse(fields.take("level"));
		return (player, levels) -> level.contains(levels);
	}

	private static Test<Double> parseEnderEye(final Fields fields) {
		Range range = Range.parse(fields.take("distance"));
		return (player, distance) -> range.contains(distance);
	}

	private static Test<Entity> parseEntity(final Fields fields) {
		Predicate<Situation> entity = condition(fields, "entity");
		return (player, found) -> entity.test(Situation.about(found, player));
	}

	/** The animals can be either way round. */
	private static Test<Breeding> parseBreeding(final Fields fields) {
		Predicate<Situation> parent = condition(fields, "parent");
		Predicate<Situation> partner = condition(fields, "partner");
		Predicate<Situation> child = condition(fields, "child");
		return (player, breeding) -> {
			Situation one = Situation.about(breeding.parent, player);
			Situation other = Situation.about(breeding.partner, player);
			return child.test(Situation.about(breeding.child, player))
					&& (parent.test(one) && partner.test(other) || parent.test(other) && partner.test(one));
		};
	}

	private static Test<Breeding> parseCure(final Fields fields) {
		Predicate<Situation> zombie = condition(fields, "zombie");
		Predicate<Situation> villager = condition(fields, "villager");
		return (player, cure) -> zombie.test(Situation.about(cure.parent, player)) && villager.test(Situation.about(cure.child, player));
	}

	private static Test<EntityUse> parseUse(final Fields fields, final String entityName) {
		Predicate<Situation> entity = condition(fields, entityName);
		boolean hasItem = fields.has("item");
		Predicate<ItemStack> item = ItemTests.parse(fields.take("item"));
		return (player, use) -> entity.test(Situation.about(use.entity, player)) && (!hasItem || use.item != null && item.test(use.item));
	}

	/** What is hooked may itself be an item. */
	private static Test<EntityUse> parseFishing(final Fields fields) {
		Predicate<ItemStack> rod = ItemTests.parse(fields.take("rod"));
		Predicate<Situation> entity = condition(fields, "entity");
		boolean hasItem = fields.has("item");
		Predicate<ItemStack> item = ItemTests.parse(fields.take("item"));
		return (player, catching) -> {
			ItemStack held = player.getHeldItem();
			ItemStack found = catching.entity instanceof EntityItem ? ((EntityItem) catching.entity).getEntityItem() : catching.item;
			return held != null && rod.test(held) && entity.test(Situation.about(catching.entity, player))
					&& (!hasItem || found != null && item.test(found));
		};
	}

	private static Test<Void> parseEffects(final Fields fields) {
		EntityTest player = EntityTest.withEffects(fields.take("effects"));
		return (who, what) -> player.test(who.worldObj, who.getPositionVector(), who);
	}

	private static Test<BlockUse> parseBlockUse(final Fields fields) {
		Predicate<Situation> location = condition(fields, "location");
		return (player, use) -> location.test(use.by(player));
	}

	private static Test<DimensionChange> parseDimensions(final Fields fields) {
		Integer from = fields.has("from") ? (Integer) LocationTest.dimension(fields.text("from", null)) : null;
		Integer to = fields.has("to") ? (Integer) LocationTest.dimension(fields.text("to", null)) : null;
		return (player, change) -> (from == null || from == change.from) && (to == null || to == change.to);
	}

	private static Test<Travel> parseTravel(final Fields fields) {
		LocationTest start = LocationTest.parse(fields.take("start_position"));
		DistanceTest distance = DistanceTest.parse(fields.take("distance"));
		return (player, travel) -> start.test(player.worldObj, travel.start) && distance.test(travel.start, player.getPositionVector());
	}

	private static Test<Travel> parseLevitation(final Fields fields) {
		DistanceTest distance = DistanceTest.parse(fields.take("distance"));
		Range duration = Range.parse(fields.take("duration"));
		return (player, travel) -> distance.test(travel.start, player.getPositionVector()) && duration.contains(travel.duration);
	}

	/** Whether what has happened to a player is what an advancement asks for. */
	@FunctionalInterface
	public interface Test<T> {
		boolean test(EntityPlayerMP player, T what);
	}
}
