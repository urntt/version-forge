package com.urntt.version.command.parse;

import com.urntt.version.command.Replies;
import com.urntt.version.mixin.command.ListTypeAccessor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagByteArray;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;

/** Where something is in the data of an entity, a block, or an item, such as {@code Inventory[{Slot:0b}].tag.display}. */
public final class DataPath {
	private static final String ENDS_OF_NAMES = " \"'[]{}.";

	private final List<Step> steps;
	private final List<Integer> ends;
	private final String text;

	private DataPath(final List<Step> steps, final List<Integer> ends, final String text) {
		this.steps = steps;
		this.ends = ends;
		this.text = text;
	}

	public static DataPath read(final CommandReader reader) throws CommandException {
		List<Step> steps = new ArrayList<>();
		List<Integer> ends = new ArrayList<>();
		int start = reader.place();
		while (reader.hasNext() && reader.peek() != ' ') {
			steps.add(readStep(reader, steps.isEmpty()));
			ends.add(reader.place() - start);
			if (reader.hasNext() && reader.peek() != ' ' && reader.peek() != '[' && reader.peek() != '{') {
				reader.expect('.');
				if (!reader.hasNext() || reader.peek() == ' ') {
					throw reader.error("commands.version.parse.path");
				}
			}
		}
		if (steps.isEmpty()) {
			throw reader.error("commands.version.parse.path");
		}
		int end = reader.place();
		reader.goTo(start);
		StringBuilder text = new StringBuilder();
		while (reader.place() < end) {
			text.append(reader.next());
		}
		return new DataPath(steps, ends, text.toString());
	}

	private static Step readStep(final CommandReader reader, final boolean isFirst) throws CommandException {
		if (reader.skip('[')) {
			if (reader.skip(']')) {
				return new Elements(null);
			}
			Step step = reader.peek() == '{' ? new Elements(Snbt.readCompound(reader)) : new Element(reader.whole());
			reader.expect(']');
			return step;
		}
		if (reader.peek() == '{') {
			if (!isFirst) {
				throw reader.error("commands.version.parse.path");
			}
			return new Field(null, Snbt.readCompound(reader));
		}
		String name;
		if (reader.isQuote()) {
			name = reader.string();
		} else {
			StringBuilder letters = new StringBuilder();
			while (reader.hasNext() && ENDS_OF_NAMES.indexOf(reader.peek()) < 0) {
				letters.append(reader.next());
			}
			name = letters.toString();
		}
		if (name.isEmpty()) {
			throw reader.error("commands.version.parse.path");
		}
		return new Field(name, reader.peek() == '{' ? Snbt.readCompound(reader) : null);
	}

	/** Everything there is at this path, empty if there is nothing. */
	public List<NBTBase> find(final NBTTagCompound root) {
		return this.find(root, this.steps.size());
	}

	private List<NBTBase> find(final NBTTagCompound root, final int depth) {
		List<NBTBase> found = Collections.singletonList(root);
		for (Step step : this.steps.subList(0, depth)) {
			List<NBTBase> next = new ArrayList<>();
			found.forEach(tag -> step.find(tag, next));
			found = next;
		}
		return found;
	}

	/** What {@link #find} does, for those who need something to be there. */
	public List<NBTBase> need(final ICommandSender sender, final NBTTagCompound root) throws CommandException {
		List<NBTBase> found = this.find(root);
		if (found.isEmpty()) {
			for (int depth = 1; depth <= this.steps.size(); depth++) {
				if (this.find(root, depth).isEmpty()) {
					throw failure(sender, "commands.version.path_nothing", this.text.substring(0, this.ends.get(depth - 1)));
				}
			}
		}
		return found;
	}

	/** The same for those who need exactly one thing to be there. */
	public NBTBase needOne(final ICommandSender sender, final NBTTagCompound root) throws CommandException {
		List<NBTBase> found = this.need(sender, root);
		if (found.size() != 1) {
			throw failure(sender, "commands.version.data.get.multiple");
		}
		return found.get(0);
	}

	/** What holds the last step, made where it is missing. */
	private List<NBTBase> parents(final ICommandSender sender, final NBTTagCompound root) throws CommandException {
		List<NBTBase> found = Collections.singletonList(root);
		for (int index = 0; index < this.steps.size() - 1; index++) {
			found = make(this.steps.get(index), found, this.steps.get(index + 1)::parent);
			if (found.isEmpty()) {
				throw failure(sender, "commands.version.path_nothing", this.text.substring(0, this.ends.get(index)));
			}
		}
		return found;
	}

	private static List<NBTBase> make(final Step step, final List<NBTBase> parents, final Supplier<NBTBase> value) {
		List<NBTBase> made = new ArrayList<>();
		parents.forEach(tag -> step.make(tag, value, made));
		return made;
	}

	/** Everything at this path, which is made with {@code value} where it is missing. */
	public List<NBTBase> findOrMake(final ICommandSender sender, final NBTTagCompound root, final Supplier<NBTBase> value)
			throws CommandException {
		return make(this.steps.get(this.steps.size() - 1), this.parents(sender, root), value);
	}

	/** Puts copies of {@code value} there, and returns how many places have changed. */
	public int set(final ICommandSender sender, final NBTTagCompound root, final NBTBase value) throws CommandException {
		int changed = 0;
		for (NBTBase parent : this.parents(sender, root)) {
			changed += this.steps.get(this.steps.size() - 1).set(parent, value);
		}
		return changed;
	}

	/** Takes everything there away, and returns how much it was. */
	public int remove(final NBTTagCompound root) {
		int removed = 0;
		for (NBTBase parent : this.find(root, this.steps.size() - 1)) {
			removed += this.steps.get(this.steps.size() - 1).remove(parent);
		}
		return removed;
	}

	/** @param sender null in tests */
	private static CommandException failure(final ICommandSender sender, final String key, final Object... args) {
		return sender == null ? new CommandException(key, args) : Replies.failure(sender, key, args);
	}

	@Override
	public String toString() {
		return this.text;
	}

	private static boolean fits(final NBTTagCompound pattern, final NBTBase tag) {
		return pattern == null || NBTUtil.func_181123_a(pattern, tag, true);
	}

	private interface Step {
		void find(NBTBase parent, List<NBTBase> found);

		void make(NBTBase parent, Supplier<NBTBase> value, List<NBTBase> found);

		/** What this step looks into. */
		NBTBase parent();

		int set(NBTBase parent, NBTBase value);

		int remove(NBTBase parent);
	}

	/** A field of a compound, or the root if there is no name; only one that has what the pattern has. */
	private static final class Field implements Step {
		private final String name;
		private final NBTTagCompound pattern;

		private Field(final String name, final NBTTagCompound pattern) {
			this.name = name;
			this.pattern = pattern;
		}

		@Override
		public void find(final NBTBase parent, final List<NBTBase> found) {
			if (parent instanceof NBTTagCompound) {
				NBTBase tag = this.name == null ? parent : ((NBTTagCompound) parent).getTag(this.name);
				if (tag != null && fits(this.pattern, tag)) {
					found.add(tag);
				}
			}
		}

		@Override
		public void make(final NBTBase parent, final Supplier<NBTBase> value, final List<NBTBase> found) {
			if (this.name != null && parent instanceof NBTTagCompound && !((NBTTagCompound) parent).hasKey(this.name)) {
				((NBTTagCompound) parent).setTag(this.name, this.pattern == null ? value.get() : this.pattern.copy());
			}
			this.find(parent, found);
		}

		@Override
		public NBTBase parent() {
			return new NBTTagCompound();
		}

		@Override
		public int set(final NBTBase parent, final NBTBase value) {
			if (this.name == null || !(parent instanceof NBTTagCompound)) {
				return 0;
			}
			NBTBase old = ((NBTTagCompound) parent).getTag(this.name);
			if (this.pattern != null && (old == null || !fits(this.pattern, old)) || value.equals(old)) {
				return 0;
			}
			((NBTTagCompound) parent).setTag(this.name, value.copy());
			return 1;
		}

		@Override
		public int remove(final NBTBase parent) {
			List<NBTBase> found = new ArrayList<>();
			this.find(parent, found);
			if (this.name == null || found.isEmpty()) {
				return 0;
			}
			((NBTTagCompound) parent).removeTag(this.name);
			return 1;
		}
	}

	/** An element of a list, counted from the end if below 0. */
	private static final class Element implements Step {
		private final int index;

		private Element(final int index) {
			this.index = index;
		}

		private int index(final NBTBase parent) {
			int count = Lists.count(parent);
			int place = this.index < 0 ? count + this.index : this.index;
			return place >= 0 && place < count ? place : -1;
		}

		@Override
		public void find(final NBTBase parent, final List<NBTBase> found) {
			int place = this.index(parent);
			if (place >= 0) {
				found.add(Lists.get(parent, place));
			}
		}

		@Override
		public void make(final NBTBase parent, final Supplier<NBTBase> value, final List<NBTBase> found) {
			this.find(parent, found);
		}

		@Override
		public NBTBase parent() {
			return new NBTTagList();
		}

		@Override
		public int set(final NBTBase parent, final NBTBase value) {
			int place = this.index(parent);
			return place >= 0 && !Lists.get(parent, place).equals(value) && Lists.set(parent, place, value) ? 1 : 0;
		}

		@Override
		public int remove(final NBTBase parent) {
			int place = this.index(parent);
			return place >= 0 && Lists.remove(parent, place) ? 1 : 0;
		}
	}

	/** All elements of a list, or those that have what the pattern has. */
	private static final class Elements implements Step {
		private final NBTTagCompound pattern;

		private Elements(final NBTTagCompound pattern) {
			this.pattern = pattern;
		}

		@Override
		public void find(final NBTBase parent, final List<NBTBase> found) {
			for (int index = 0; index < Lists.count(parent); index++) {
				NBTBase element = Lists.get(parent, index);
				if (fits(this.pattern, element)) {
					found.add(element);
				}
			}
		}

		@Override
		public void make(final NBTBase parent, final Supplier<NBTBase> value, final List<NBTBase> found) {
			this.find(parent, found);
			if (found.isEmpty() && parent instanceof NBTTagList) {
				((NBTTagList) parent).appendTag(this.pattern == null ? value.get() : this.pattern.copy());
				this.find(parent, found);
			}
		}

		@Override
		public NBTBase parent() {
			return new NBTTagList();
		}

		@Override
		public int set(final NBTBase parent, final NBTBase value) {
			int changed = 0;
			boolean isFound = false;
			for (int index = 0; index < Lists.count(parent); index++) {
				NBTBase element = Lists.get(parent, index);
				if (fits(this.pattern, element)) {
					isFound = true;
					changed += !element.equals(value) && Lists.set(parent, index, value) ? 1 : 0;
				}
			}
			if (!isFound && parent instanceof NBTTagList && Lists.insert(parent, Lists.count(parent), value)) {
				changed++;
			}
			return changed;
		}

		@Override
		public int remove(final NBTBase parent) {
			int removed = 0;
			for (int index = Lists.count(parent) - 1; index >= 0; index--) {
				removed += fits(this.pattern, Lists.get(parent, index)) && Lists.remove(parent, index) ? 1 : 0;
			}
			return removed;
		}
	}

	/** Lists and arrays, which newer versions treat alike. An array of 1.8.9 keeps its length. */
	public static final class Lists {
		private Lists() {
		}

		public static boolean isList(final NBTBase tag) {
			return tag instanceof NBTTagList || tag instanceof NBTTagIntArray || tag instanceof NBTTagByteArray;
		}

		public static int count(final NBTBase tag) {
			return tag instanceof NBTTagList ? ((NBTTagList) tag).tagCount()
					: tag instanceof NBTTagIntArray ? ((NBTTagIntArray) tag).getIntArray().length
							: tag instanceof NBTTagByteArray ? ((NBTTagByteArray) tag).getByteArray().length : 0;
		}

		public static NBTBase get(final NBTBase tag, final int index) {
			return tag instanceof NBTTagList ? ((NBTTagList) tag).get(index)
					: tag instanceof NBTTagIntArray ? new NBTTagInt(((NBTTagIntArray) tag).getIntArray()[index])
							: new NBTTagByte(((NBTTagByteArray) tag).getByteArray()[index]);
		}

		static boolean set(final NBTBase tag, final int index, final NBTBase value) {
			if (tag instanceof NBTTagList) {
				NBTTagList list = (NBTTagList) tag;
				// The only element may be of another type.
				if (list.tagCount() == 1) {
					list.removeTag(0);
					return insert(list, 0, value);
				}
				if (list.getTagType() != value.getId()) {
					return false;
				}
				list.set(index, value.copy());
				return true;
			}
			if (!(value instanceof NBTBase.NBTPrimitive)) {
				return false;
			}
			if (tag instanceof NBTTagIntArray) {
				((NBTTagIntArray) tag).getIntArray()[index] = ((NBTBase.NBTPrimitive) value).getInt();
			} else {
				((NBTTagByteArray) tag).getByteArray()[index] = ((NBTBase.NBTPrimitive) value).getByte();
			}
			return true;
		}

		/** Whether a list takes a copy of {@code value} at a place, which only one with elements of the same type does. */
		public static boolean insert(final NBTBase tag, final int index, final NBTBase value) {
			if (!(tag instanceof NBTTagList)) {
				return false;
			}
			NBTTagList list = (NBTTagList) tag;
			if (list.tagCount() > 0 && list.getTagType() != value.getId()) {
				return false;
			}
			List<NBTBase> after = new ArrayList<>();
			while (list.tagCount() > index) {
				after.add(0, list.removeTag(list.tagCount() - 1));
			}
			clearType(list);
			list.appendTag(value.copy());
			after.forEach(list::appendTag);
			return true;
		}

		static boolean remove(final NBTBase tag, final int index) {
			if (!(tag instanceof NBTTagList)) {
				return false;
			}
			((NBTTagList) tag).removeTag(index);
			clearType((NBTTagList) tag);
			return true;
		}

		/** An empty list of 1.8.9 remembers the type of what it had. */
		private static void clearType(final NBTTagList list) {
			if (list.tagCount() == 0 && list instanceof ListTypeAccessor) {
				((ListTypeAccessor) list).version$setTagType((byte) 0);
			}
		}
	}
}
