package com.urntt.version.command.data;

import com.urntt.version.command.parse.CommandReader;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.command.CommandException;

/** The names that newer commands have for the places where a block or an entity has items, and the numbers behind them. */
public final class ItemSlots {
	public static final int ENDER_CHEST = 200;
	public static final int VILLAGER = 300;
	public static final int HORSE = 500;
	public static final int CRAFTING = 500;
	public static final int MAIN_HAND = 98;
	public static final int OFFHAND = 99;
	/** The boots; the rest of the armor follows. */
	public static final int FEET = 100;
	public static final int HEAD = 103;
	public static final int BODY = 105;
	public static final int SADDLE = 106;
	/** What makes a horse carry a chest, or what a player holds with the mouse. */
	public static final int CHEST = 499;

	private static final String OLDER = "slot.";
	private static final Map<String, int[]> NAMES = new LinkedHashMap<>();

	static {
		name("contents", 0);
		names("container.", 0, 54);
		names("hotbar.", 0, 9);
		names("inventory.", 9, 27);
		names("enderchest.", ENDER_CHEST, 27);
		names("mob.inventory.", VILLAGER, 8);
		names("horse.", HORSE, 15);
		name("weapon", MAIN_HAND);
		name("weapon.mainhand", MAIN_HAND);
		name("weapon.offhand", OFFHAND);
		name("weapon.*", MAIN_HAND, OFFHAND);
		name("armor.head", HEAD);
		name("armor.chest", FEET + 2);
		name("armor.legs", FEET + 1);
		name("armor.feet", FEET);
		name("armor.body", BODY);
		name("armor.*", HEAD, FEET + 2, FEET + 1, FEET, BODY);
		name("saddle", SADDLE);
		name("horse.chest", CHEST);
		name("player.cursor", CHEST);
		names("player.crafting.", CRAFTING, 4);
	}

	private ItemSlots() {
	}

	private static void name(final String name, final int... slots) {
		NAMES.put(name, slots);
	}

	private static void names(final String start, final int first, final int count) {
		for (int index = 0; index < count; index++) {
			name(start + index, first + index);
		}
		name(start + "*", IntStream.range(first, first + count).toArray());
	}

	/** The numbers behind a name, which may be one of 1.8.9; null if there is no such place. */
	static int[] find(final String name) {
		String newer = name.startsWith(OLDER) ? name.substring(OLDER.length()) : name;
		if (!newer.equals(name)) {
			newer = newer.replace("villager.", "mob.inventory.").replace("horse.saddle", "saddle").replace("horse.armor", "armor.body");
		}
		return NAMES.get(newer);
	}

	static Collection<String> names() {
		return NAMES.keySet();
	}

	/** Reads a name of one place or several. */
	public static Named read(final CommandReader reader) throws CommandException {
		int start = reader.place();
		reader.suggest(ItemSlots::names);
		String name = reader.part();
		int[] slots = find(name);
		if (slots == null) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.slot", name);
		}
		return new Named(name, slots);
	}

	/** One place or several, and how the command calls them. */
	public static final class Named {
		public final String name;
		public final int[] slots;

		private Named(final String name, final int[] slots) {
			this.name = name;
			this.slots = slots;
		}
	}
}
