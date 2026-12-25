package com.urntt.version.command.data;

import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Snbt;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.ResourceLocation;

/** An item as commands name it, with 1.8.9's names and data: {@code wool 5 14} or {@code stone_sword{ench:[{id:16,lvl:2}]}}. */
public final class ItemText {
	private static final int MOST = 64;

	private ItemText() {
	}

	private static List<String> names() {
		return Item.itemRegistry.getKeys().stream().map(ResourceLocation::toString).collect(Collectors.toList());
	}

	private static Item readItem(final CommandReader reader) throws CommandException {
		int start = reader.place();
		String name = reader.name(ItemText::names);
		Item item = name.isEmpty() ? null : Item.itemRegistry.getObject(new ResourceLocation(name));
		if (item == null) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.item", name);
		}
		return item;
	}

	/** Reads an item, what it has, how many, and which kind of it; null for air. */
	public static ItemStack read(final CommandReader reader) throws CommandException {
		if (reader.peekPart().equals("air") || reader.peekPart().equals("minecraft:air")) {
			reader.part();
			return null;
		}
		ItemStack stack = new ItemStack(readItem(reader));
		if (reader.peek() == '{') {
			stack.setTagCompound(Snbt.readCompound(reader));
		}
		if (reader.hasNextPart()) {
			stack.stackSize = reader.whole(1, MOST);
			if (reader.hasNextPart()) {
				stack.setItemDamage(reader.whole(0, Short.MAX_VALUE));
			}
		}
		return stack;
	}

	/** Reads which items are meant: all with {@code *}, or those with this name that have all of this data. */
	public static Predicate<ItemStack> readTest(final CommandReader reader) throws CommandException {
		Item item = null;
		if (!reader.skip('*')) {
			item = readItem(reader);
		}
		Item expected = item;
		NBTTagCompound data = reader.peek() == '{' ? Snbt.readCompound(reader) : null;
		return stack -> stack != null && (expected == null || stack.getItem() == expected)
				&& (data == null || NBTUtil.func_181123_a(data, stack.getTagCompound(), true));
	}
}
