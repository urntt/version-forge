package com.urntt.version.command.parse;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.regex.Pattern;
import net.minecraft.command.CommandException;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagByteArray;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagLong;
import net.minecraft.nbt.NBTTagShort;
import net.minecraft.nbt.NBTTagString;
import net.minecraftforge.common.util.Constants.NBT;

/** The newer game's text for the data of entities, blocks, and items, such as {@code {Health:5.0f,Tags:["a"]}}. */
public final class Snbt {
	private static final Pattern WHOLE = Pattern.compile("[-+]?(?:0|[1-9][0-9]*)");
	private static final Pattern DECIMAL = Pattern.compile("[-+]?(?:[0-9]+\\.[0-9]*|\\.[0-9]+|[0-9]+)(?:[eE][-+]?[0-9]+)?");
	private static final Pattern PLAIN_NAME = Pattern.compile("[A-Za-z0-9._+-]+");

	private Snbt() {
	}

	public static NBTTagCompound readCompound(final CommandReader reader) throws CommandException {
		reader.expect('{');
		NBTTagCompound compound = new NBTTagCompound();
		reader.skipSpaces();
		while (reader.hasNext() && reader.peek() != '}') {
			String name = reader.string();
			if (name.isEmpty()) {
				throw reader.error("commands.version.parse.key");
			}
			reader.skipSpaces();
			reader.expect(':');
			compound.setTag(name, read(reader));
			if (!hasMore(reader)) {
				break;
			}
		}
		reader.expect('}');
		return compound;
	}

	/** Whether a comma follows. */
	private static boolean hasMore(final CommandReader reader) {
		reader.skipSpaces();
		boolean isComma = reader.skip(',');
		reader.skipSpaces();
		return isComma;
	}

	public static NBTBase read(final CommandReader reader) throws CommandException {
		reader.skipSpaces();
		if (!reader.hasNext()) {
			throw reader.error("commands.version.parse.value");
		}
		if (reader.peek() == '{') {
			return readCompound(reader);
		}
		if (reader.peek() == '[') {
			return readList(reader);
		}
		if (reader.isQuote()) {
			return new NBTTagString(reader.string());
		}
		String word = reader.word();
		if (word.isEmpty()) {
			throw reader.error("commands.version.parse.value");
		}
		return typed(word);
	}

	private static NBTBase readList(final CommandReader reader) throws CommandException {
		reader.expect('[');
		int start = reader.place();
		String type = reader.word();
		if (type.length() == 1 && reader.skip(';')) {
			return readArray(reader, type.charAt(0));
		}
		reader.goTo(start);
		NBTTagList list = new NBTTagList();
		reader.skipSpaces();
		while (reader.hasNext() && reader.peek() != ']') {
			int place = reader.place();
			NBTBase element = read(reader);
			if (list.tagCount() > 0 && list.getTagType() != element.getId()) {
				reader.goTo(place);
				throw reader.error("commands.version.parse.list");
			}
			list.appendTag(element);
			if (!hasMore(reader)) {
				break;
			}
		}
		reader.expect(']');
		return list;
	}

	private static NBTBase readArray(final CommandReader reader, final char type) throws CommandException {
		if (type != 'B' && type != 'I') {
			throw reader.error("commands.version.parse.array", String.valueOf(type));
		}
		List<Integer> numbers = new ArrayList<>();
		reader.skipSpaces();
		while (reader.hasNext() && reader.peek() != ']') {
			NBTBase number = read(reader);
			if (!(number instanceof NBTBase.NBTPrimitive)) {
				throw reader.error("commands.version.parse.list");
			}
			numbers.add(((NBTBase.NBTPrimitive) number).getInt());
			if (!hasMore(reader)) {
				break;
			}
		}
		reader.expect(']');
		if (type == 'I') {
			return new NBTTagIntArray(numbers.stream().mapToInt(Integer::intValue).toArray());
		}
		byte[] bytes = new byte[numbers.size()];
		for (int index = 0; index < bytes.length; index++) {
			bytes[index] = numbers.get(index).byteValue();
		}
		return new NBTTagByteArray(bytes);
	}

	/** A number, true or false, or else a text. */
	private static NBTBase typed(final String word) {
		if (word.equals("true") || word.equals("false")) {
			return new NBTTagByte((byte) (word.equals("true") ? 1 : 0));
		}
		String number = word.substring(0, word.length() - 1);
		try {
			char suffix = Character.toLowerCase(word.charAt(word.length() - 1));
			if (WHOLE.matcher(word).matches()) {
				return new NBTTagInt(Integer.parseInt(word));
			}
			if (DECIMAL.matcher(word).matches() && word.contains(".")) {
				return new NBTTagDouble(Double.parseDouble(word));
			}
			if (suffix == 'f' && DECIMAL.matcher(number).matches()) {
				return new NBTTagFloat(Float.parseFloat(number));
			}
			if (suffix == 'd' && DECIMAL.matcher(number).matches()) {
				return new NBTTagDouble(Double.parseDouble(number));
			}
			if (WHOLE.matcher(number).matches()) {
				switch (suffix) {
				case 'b':
					return new NBTTagByte(Byte.parseByte(number));
				case 's':
					return new NBTTagShort(Short.parseShort(number));
				case 'l':
					return new NBTTagLong(Long.parseLong(number));
				case 'i':
					return new NBTTagInt(Integer.parseInt(number));
				default:
					break;
				}
			}
		} catch (NumberFormatException e) {
			// Too big for its type, which leaves a text.
			return new NBTTagString(word);
		}
		return new NBTTagString(word);
	}

	public static String write(final NBTBase tag) {
		StringBuilder text = new StringBuilder();
		write(tag, text);
		return text.toString();
	}

	private static void write(final NBTBase tag, final StringBuilder text) {
		switch (tag.getId()) {
		case NBT.TAG_COMPOUND:
			NBTTagCompound compound = (NBTTagCompound) tag;
			text.append('{');
			String separator = "";
			for (String name : new TreeSet<>(compound.getKeySet())) {
				text.append(separator).append(PLAIN_NAME.matcher(name).matches() ? name : quote(name)).append(": ");
				write(compound.getTag(name), text);
				separator = ", ";
			}
			text.append('}');
			break;
		case NBT.TAG_LIST:
			NBTTagList list = (NBTTagList) tag;
			text.append('[');
			for (int index = 0; index < list.tagCount(); index++) {
				text.append(index == 0 ? "" : ", ");
				write(get(list, index), text);
			}
			text.append(']');
			break;
		case NBT.TAG_BYTE_ARRAY:
			text.append("[B;");
			String comma = " ";
			for (byte number : ((NBTTagByteArray) tag).getByteArray()) {
				text.append(comma).append(number).append('B');
				comma = ", ";
			}
			text.append(']');
			break;
		case NBT.TAG_INT_ARRAY:
			text.append("[I;");
			String start = " ";
			for (int number : ((NBTTagIntArray) tag).getIntArray()) {
				text.append(start).append(number);
				start = ", ";
			}
			text.append(']');
			break;
		case NBT.TAG_STRING:
			text.append(quote(((NBTTagString) tag).getString()));
			break;
		case NBT.TAG_FLOAT:
			text.append(((NBTTagFloat) tag).getFloat()).append('f');
			break;
		case NBT.TAG_DOUBLE:
			text.append(((NBTTagDouble) tag).getDouble()).append('d');
			break;
		case NBT.TAG_BYTE:
			text.append(((NBTBase.NBTPrimitive) tag).getByte()).append('b');
			break;
		case NBT.TAG_SHORT:
			text.append(((NBTBase.NBTPrimitive) tag).getShort()).append('s');
			break;
		case NBT.TAG_LONG:
			text.append(((NBTBase.NBTPrimitive) tag).getLong()).append('L');
			break;
		default:
			text.append(tag.toString().toLowerCase(Locale.ROOT));
			break;
		}
	}

	private static String quote(final String text) {
		char quote = text.indexOf('"') >= 0 && text.indexOf('\'') < 0 ? '\'' : '"';
		return quote + text.replace("\\", "\\\\").replace(String.valueOf(quote), "\\" + quote) + quote;
	}

	/** An element of a list, of any type. */
	static NBTBase get(final NBTTagList list, final int index) {
		// The list has no other method that does not turn some types into empty ones.
		return index < 0 || index >= list.tagCount() ? null : list.get(index);
	}
}
