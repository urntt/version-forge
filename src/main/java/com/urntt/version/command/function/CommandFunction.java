package com.urntt.version.command.function;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.Snbt;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.command.CommandException;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.ResourceLocation;

/** The commands of one file. Those that start with {@code $} have gaps like {@code $(name)}, which are filled in for each run. */
public final class CommandFunction {
	private static final char COMMENT = '#';
	private static final char WITH_GAPS = '$';
	private static final char CONTINUED = '\\';
	private static final Pattern GAP = Pattern.compile("\\$\\(([^)]*)\\)");
	private static final Pattern NAME = Pattern.compile("\\w+");

	public final ResourceLocation id;
	private final List<String> lines;
	private final Set<String> gaps = new LinkedHashSet<>();

	private CommandFunction(final ResourceLocation id, final List<String> lines) {
		this.id = id;
		this.lines = lines;
	}

	/** @throws IllegalArgumentException if a line is wrong, with what is wrong and where */
	static CommandFunction parse(final ResourceLocation id, final String text) {
		CommandFunction function = new CommandFunction(id, new ArrayList<>());
		String[] lines = text.split("\r?\n", -1);
		for (int index = 0; index < lines.length; index++) {
			int number = index + 1;
			String line = lines[index].trim();
			while (!line.isEmpty() && line.charAt(line.length() - 1) == CONTINUED) {
				if (++index == lines.length) {
					throw new IllegalArgumentException("line " + number + " goes on after the end of the file");
				}
				line = line.substring(0, line.length() - 1) + lines[index].trim();
			}
			if (line.isEmpty() || line.charAt(0) == COMMENT) {
				continue;
			}
			if (line.charAt(0) == '/') {
				throw new IllegalArgumentException("line " + number + " starts with a slash, which commands in a function do not have");
			}
			if (line.charAt(0) == WITH_GAPS) {
				function.addGaps(line, number);
			}
			function.lines.add(line);
		}
		return function;
	}

	private void addGaps(final String line, final int number) {
		Matcher gap = GAP.matcher(line);
		int count = this.gaps.size();
		boolean isAny = false;
		while (gap.find()) {
			if (!NAME.matcher(gap.group(1)).matches()) {
				throw new IllegalArgumentException("line " + number + " has a wrong name in " + gap.group());
			}
			this.gaps.add(gap.group(1));
			isAny = true;
		}
		if (!isAny && this.gaps.size() == count) {
			throw new IllegalArgumentException("line " + number + " starts with $ but has no $(name)");
		}
	}

	boolean hasGaps() {
		return !this.gaps.isEmpty();
	}

	/** The commands with everything filled in. */
	List<String> commands(final CommandSource source, final NBTTagCompound arguments) throws CommandException {
		if (!this.hasGaps()) {
			return this.lines;
		}
		if (arguments == null) {
			throw Replies.failure(source, "commands.version.function.missing_arguments", Functions.name(this.id));
		}
		for (String gap : this.gaps) {
			if (!arguments.hasKey(gap)) {
				throw Replies.failure(source, "commands.version.function.missing_argument", Functions.name(this.id), gap);
			}
		}
		List<String> commands = new ArrayList<>();
		for (String line : this.lines) {
			if (line.charAt(0) != WITH_GAPS) {
				commands.add(line);
				continue;
			}
			Matcher gap = GAP.matcher(line.substring(1));
			StringBuffer command = new StringBuffer();
			while (gap.find()) {
				gap.appendReplacement(command, Matcher.quoteReplacement(text(arguments.getTag(gap.group(1)))));
			}
			commands.add(gap.appendTail(command).toString());
		}
		return commands;
	}

	/** A value as it stands in a command: numbers without the letter of their type, texts without quotes. */
	private static String text(final NBTBase value) {
		if (value instanceof NBTTagString) {
			return ((NBTTagString) value).getString();
		}
		if (value instanceof NBTTagFloat || value instanceof NBTTagDouble) {
			return new BigDecimal(value instanceof NBTTagFloat ? Float.toString(((NBTTagFloat) value).getFloat())
					: Double.toString(((NBTTagDouble) value).getDouble())).stripTrailingZeros().toPlainString();
		}
		return value instanceof NBTBase.NBTPrimitive ? Long.toString(((NBTBase.NBTPrimitive) value).getLong()) : Snbt.write(value);
	}
}
