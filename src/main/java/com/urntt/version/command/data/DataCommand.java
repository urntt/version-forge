package com.urntt.version.command.data;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.DataPath;
import com.urntt.version.command.parse.Snbt;
import com.urntt.version.feature.Features;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.command.CommandException;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.MathHelper;

/** {@link Features#DATA_COMMANDS}: {@code /data get|merge|modify|remove} for the data of blocks, entities, and storages. */
public final class DataCommand extends ReadCommand {
	private static final int OPERATOR = 2;

	public DataCommand() {
		super(Features.DATA_COMMANDS, "data", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		String action = reader.choice("get", "merge", "modify", "remove");
		reader.nextPart();
		DataHolder.Reference reference = DataHolder.read(reader);
		switch (action) {
		case "get":
			return get(source, reader, reference);
		case "merge":
			reader.nextPart();
			NBTTagCompound added = Snbt.readCompound(reader);
			reader.end();
			DataHolder holder = reference.in(source);
			NBTTagCompound old = holder.get();
			NBTTagCompound merged = (NBTTagCompound) old.copy();
			merged.merge(added);
			return change(source, holder, merged, old.equals(merged) ? 0 : 1);
		case "remove":
			reader.nextPart();
			DataPath path = DataPath.read(reader);
			reader.end();
			DataHolder changed = reference.in(source);
			NBTTagCompound data = changed.get();
			return change(source, changed, data, path.remove(data));
		default:
			return modify(source, reader, reference);
		}
	}

	/** @param count how many places are others than before */
	private static int change(final CommandSource source, final DataHolder holder, final NBTTagCompound data, final int count)
			throws CommandException {
		if (count == 0) {
			throw Replies.failure(source, "commands.version.data.merge.failed");
		}
		holder.set(source, data);
		holder.tellModified(source);
		return count;
	}

	private static int get(final CommandSource source, final CommandReader reader, final DataHolder.Reference reference) throws CommandException {
		if (!reader.hasNextPart()) {
			reader.end();
			DataHolder holder = reference.in(source);
			holder.tellData(source, Snbt.write(holder.get()));
			return 1;
		}
		DataPath path = DataPath.read(reader);
		if (!reader.hasNextPart()) {
			reader.end();
			DataHolder holder = reference.in(source);
			NBTBase tag = path.needOne(source, holder.get());
			holder.tellData(source, Snbt.write(tag));
			return number(tag);
		}
		double scale = reader.decimal();
		reader.end();
		DataHolder holder = reference.in(source);
		NBTBase tag = path.needOne(source, holder.get());
		if (!(tag instanceof NBTBase.NBTPrimitive)) {
			throw Replies.failure(source, "commands.version.data.get.invalid", path);
		}
		int number = MathHelper.floor_double(((NBTBase.NBTPrimitive) tag).getDouble() * scale);
		holder.tellNumber(source, path, String.format(Locale.ROOT, "%.2f", scale), number);
		return number;
	}

	/** A number itself, or how much there is of everything else. */
	private static int number(final NBTBase tag) {
		return tag instanceof NBTBase.NBTPrimitive ? MathHelper.floor_double(((NBTBase.NBTPrimitive) tag).getDouble())
				: tag instanceof NBTTagCompound ? ((NBTTagCompound) tag).getKeySet().size()
						: tag instanceof NBTTagString ? ((NBTTagString) tag).getString().length() : DataPath.Lists.count(tag);
	}

	/** What {@code modify} does with what it has read. */
	@FunctionalInterface
	private interface Change {
		/** Answers with how many places are others than before. */
		int apply(CommandSource source, NBTTagCompound root, DataPath path, List<NBTBase> values) throws CommandException;
	}

	/** Where {@code modify} takes the values from. */
	@FunctionalInterface
	private interface Values {
		List<NBTBase> in(CommandSource source) throws CommandException;
	}

	private static int modify(final CommandSource source, final CommandReader reader, final DataHolder.Reference reference) throws CommandException {
		reader.nextPart();
		DataPath path = DataPath.read(reader);
		reader.nextPart();
		Change change = readChange(reader);
		reader.nextPart();
		Values values = readValues(reader);
		reader.end();
		DataHolder holder = reference.in(source);
		NBTTagCompound data = holder.get();
		return change(source, holder, data, change.apply(source, data, path, values.in(source)));
	}

	private static Change readChange(final CommandReader reader) throws CommandException {
		switch (reader.choice("append", "insert", "merge", "prepend", "set")) {
		case "append":
			return insertAt(-1);
		case "insert":
			reader.nextPart();
			return insertAt(reader.whole());
		case "merge":
			return DataCommand::merge;
		case "prepend":
			return insertAt(0);
		default:
			return (source, root, path, values) -> path.set(source, root, values.get(values.size() - 1));
		}
	}

	/** @param index counted from behind the end if below 0 */
	private static Change insertAt(final int index) {
		return (source, root, path, values) -> {
			int changed = 0;
			for (NBTBase list : path.findOrMake(source, root, NBTTagList::new)) {
				if (!DataPath.Lists.isList(list)) {
					throw Replies.failure(source, "commands.version.data.modify.expected_list", Snbt.write(list));
				}
				int count = DataPath.Lists.count(list);
				int place = index < 0 ? count + index + 1 : index;
				if (place < 0 || place > count) {
					throw Replies.failure(source, "commands.version.data.modify.invalid_index", place);
				}
				boolean isChanged = false;
				for (NBTBase value : values) {
					if (DataPath.Lists.insert(list, place, value.copy())) {
						place++;
						isChanged = true;
					}
				}
				changed += isChanged ? 1 : 0;
			}
			return changed;
		};
	}

	private static int merge(final CommandSource source, final NBTTagCompound root, final DataPath path, final List<NBTBase> values)
			throws CommandException {
		NBTTagCompound all = new NBTTagCompound();
		for (NBTBase value : values) {
			all.merge(compound(source, value));
		}
		int changed = 0;
		for (NBTBase tag : path.findOrMake(source, root, NBTTagCompound::new)) {
			NBTTagCompound target = compound(source, tag);
			NBTTagCompound before = (NBTTagCompound) target.copy();
			target.merge((NBTTagCompound) all.copy());
			changed += before.equals(target) ? 0 : 1;
		}
		return changed;
	}

	private static NBTTagCompound compound(final CommandSource source, final NBTBase tag) throws CommandException {
		if (!(tag instanceof NBTTagCompound)) {
			throw Replies.failure(source, "commands.version.data.modify.expected_object", Snbt.write(tag));
		}
		return (NBTTagCompound) tag;
	}

	private static Values readValues(final CommandReader reader) throws CommandException {
		String kind = reader.choice("from", "string", "value");
		reader.nextPart();
		if (kind.equals("value")) {
			NBTBase value = Snbt.read(reader);
			return source -> Collections.singletonList(value);
		}
		DataHolder.Reference reference = DataHolder.read(reader);
		DataPath path = reader.hasNextPart() ? DataPath.read(reader) : null;
		Values values = source -> {
			NBTTagCompound data = reference.in(source).get();
			return path == null ? Collections.singletonList(data) : path.need(source, data);
		};
		if (kind.equals("from")) {
			return values;
		}
		Integer start = path != null && reader.hasNextPart() ? (Integer) reader.whole() : null;
		Integer end = start != null && reader.hasNextPart() ? (Integer) reader.whole() : null;
		return source -> {
			List<NBTBase> texts = new ArrayList<>();
			for (NBTBase value : values.in(source)) {
				texts.add(new NBTTagString(part(source, text(source, value), start, end)));
			}
			return texts;
		};
	}

	private static String text(final CommandSource source, final NBTBase tag) throws CommandException {
		if (tag instanceof NBTTagString) {
			return ((NBTTagString) tag).getString();
		}
		if (!(tag instanceof NBTBase.NBTPrimitive)) {
			throw Replies.failure(source, "commands.version.data.modify.expected_value", Snbt.write(tag));
		}
		return Snbt.write(tag);
	}

	/** Both places count from the end if they are below 0. */
	private static String part(final CommandSource source, final String text, final Integer start, final Integer end) throws CommandException {
		int from = start == null ? 0 : start < 0 ? text.length() + start : start;
		int to = end == null ? text.length() : end < 0 ? text.length() + end : end;
		if (from < 0 || to > text.length() || from > to) {
			throw Replies.failure(source, "commands.version.data.modify.invalid_substring", from, to);
		}
		return text.substring(from, to);
	}
}
