package com.urntt.version.command.parse;

import com.urntt.version.command.Replies;
import com.urntt.version.text.ServerTexts;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;

/** Reads the parts of a newer command from its text, one after another. */
public final class CommandReader {
	private static final double TICKS_PER_SECOND = 20.0;
	private static final double TICKS_PER_DAY = 24_000.0;
	/** How much of the text before a mistake is told. */
	private static final int SHOWN = 10;
	private static final char SPACE = ' ';
	private static final char ESCAPE = '\\';

	private final ICommandSender sender;
	private final String text;
	/** Whether this only finds out what could come next, for someone who still types. */
	private final boolean isSuggesting;
	private final BlockPos lookedAt;
	private int place;
	private boolean isWholeNumber;
	private Collection<String> suggested = Collections.emptyList();
	private int suggestedAt;

	/** @param sender who is told of mistakes, null in tests */
	public CommandReader(final ICommandSender sender, final String text) {
		this(sender, text, false, null);
	}

	private CommandReader(final ICommandSender sender, final String text, final boolean isSuggesting, final BlockPos lookedAt) {
		this.sender = sender;
		this.text = text;
		this.isSuggesting = isSuggesting;
		this.lookedAt = lookedAt;
	}

	/** One that never comes to the end, and remembers what could stand there instead. */
	public static CommandReader suggesting(final ICommandSender sender, final String text, final BlockPos lookedAt) {
		return new CommandReader(sender, text, true, lookedAt);
	}

	public boolean isSuggesting() {
		return this.isSuggesting;
	}

	/** The block at which someone who types looks, or null. */
	public BlockPos lookedAt() {
		return this.lookedAt;
	}

	/** Tells what could come where the reader is. */
	public void suggest(final Supplier<? extends Collection<String>> options) {
		if (this.isSuggesting) {
			this.suggested = options.get();
			this.suggestedAt = this.place;
		}
	}

	public void suggest(final String... options) {
		this.suggest(() -> Arrays.asList(options));
	}

	/** The same if a whole other command follows, for which the game itself knows more. */
	public void suggestCommand(final ICommandSender source) {
		if (this.isSuggesting) {
			String command = this.text.substring(this.place);
			List<String> options = MinecraftServer.getServer().getCommandManager().getTabCompletionOptions(source, command, this.lookedAt);
			// Many commands, and those that do not exist, have none instead of an empty list.
			this.suggested = options == null ? Collections.emptyList() : options;
			this.suggestedAt = this.text.lastIndexOf(SPACE) + 1;
		}
	}

	/** What the last part of the text could be. */
	public List<String> suggestions() {
		int start = this.text.lastIndexOf(SPACE) + 1;
		if (this.suggestedAt < start) {
			return new ArrayList<>();
		}
		String before = this.text.substring(start, this.suggestedAt);
		String typed = this.text.substring(this.suggestedAt).toLowerCase(Locale.ROOT);
		return this.suggested.stream().filter(option -> !option.isEmpty() && option.toLowerCase(Locale.ROOT).startsWith(typed)).distinct()
				.map(before::concat).collect(Collectors.toList());
	}

	public ICommandSender sender() {
		return this.sender;
	}

	public int place() {
		return this.place;
	}

	public void goTo(final int newPlace) {
		this.place = newPlace;
	}

	public boolean hasNext() {
		return this.place < this.text.length();
	}

	/** The next character, or 0 at the end. */
	public char peek() {
		return this.hasNext() ? this.text.charAt(this.place) : 0;
	}

	public char next() {
		return this.text.charAt(this.place++);
	}

	public boolean skip(final char expected) {
		if (this.hasNext() && this.peek() == expected) {
			this.place++;
			return true;
		}
		return false;
	}

	public void skipSpaces() {
		while (this.hasNext() && Character.isWhitespace(this.peek())) {
			this.place++;
		}
	}

	public void expect(final char expected) throws CommandException {
		if (!this.skip(expected)) {
			throw this.error("commands.version.parse.expected", String.valueOf(expected));
		}
	}

	/** Goes to the next part of the command, of which there must be one. */
	public void nextPart() throws CommandException {
		if (!this.isEndOfPart()) {
			throw this.error("commands.version.parse.space");
		}
		this.skipSpaces();
		if (!this.hasNext() && !this.isAtSuggestion()) {
			throw this.error("commands.version.parse.incomplete");
		}
	}

	/** Goes to the next part of the command, if there is one. */
	public boolean hasNextPart() throws CommandException {
		if (!this.isEndOfPart()) {
			throw this.error("commands.version.parse.space");
		}
		this.skipSpaces();
		return this.hasNext() || this.isAtSuggestion();
	}

	/** Whether there is nothing yet where someone who types could go on. */
	private boolean isAtSuggestion() {
		return this.isSuggesting && (this.text.isEmpty() || this.text.charAt(this.text.length() - 1) == SPACE);
	}

	private boolean isEndOfPart() {
		return this.place == 0 || !this.hasNext() || this.peek() == SPACE || this.text.charAt(this.place - 1) == SPACE;
	}

	/** Ends the command, after which there must be nothing. */
	public void end() throws CommandException {
		if (this.isSuggesting || this.hasNextPart()) {
			throw this.error("commands.version.parse.too_much");
		}
	}

	/** Everything up to the next space. */
	public String part() {
		int start = this.place;
		while (this.hasNext() && this.peek() != SPACE) {
			this.place++;
		}
		return this.text.substring(start, this.place);
	}

	/** What {@link #part} would read. */
	public String peekPart() {
		int start = this.place;
		String part = this.part();
		this.place = start;
		return part;
	}

	/** Everything that is left. */
	public String rest() {
		String rest = this.text.substring(this.place);
		this.place = this.text.length();
		return rest;
	}

	private static boolean isPlain(final char character) {
		return character >= '0' && character <= '9' || character >= 'A' && character <= 'Z' || character >= 'a' && character <= 'z'
				|| character == '_' || character == '-' || character == '.' || character == '+';
	}

	/** Letters, digits, and {@code _-.+}, which need no quotes. */
	public String word() {
		int start = this.place;
		while (this.hasNext() && isPlain(this.peek())) {
			this.place++;
		}
		return this.text.substring(start, this.place);
	}

	/** One of these names, or another one. */
	public String name(final Supplier<? extends Collection<String>> options) {
		this.suggest(options);
		return this.name();
	}

	/** The same with what the names of things in the game may have, too, without the game's own namespace. */
	public String name() {
		int start = this.place;
		while (this.hasNext() && (isPlain(this.peek()) || this.peek() == ':' || this.peek() == '/')) {
			this.place++;
		}
		String name = this.text.substring(start, this.place);
		return name.startsWith("minecraft:") ? name.substring("minecraft:".length()) : name;
	}

	public boolean isQuote() {
		return this.peek() == '"' || this.peek() == '\'';
	}

	/** A word, or anything in quotes. */
	public String string() throws CommandException {
		return this.isQuote() ? this.quoted() : this.word();
	}

	private String quoted() throws CommandException {
		char quote = this.next();
		StringBuilder content = new StringBuilder();
		while (this.hasNext()) {
			char character = this.next();
			if (character == quote) {
				return content.toString();
			}
			if (character == ESCAPE) {
				if (!this.hasNext()) {
					break;
				}
				character = this.next();
				if (character == 'n') {
					character = '\n';
				} else if (character != ESCAPE && character != '"' && character != '\'') {
					this.place--;
					throw this.error("commands.version.parse.escape", String.valueOf(character));
				}
			}
			content.append(character);
		}
		throw this.error("commands.version.parse.quote");
	}

	/** The characters of a number, but not the two dots of a range. */
	private String digits() {
		int start = this.place;
		while (this.hasNext() && (this.peek() >= '0' && this.peek() <= '9' || this.peek() == '-' || this.peek() == '.' && !this.isRange())) {
			this.place++;
		}
		return this.text.substring(start, this.place);
	}

	/** Whether the two dots of a range come next. */
	public boolean isRange() {
		return this.text.startsWith("..", this.place);
	}

	public double decimal() throws CommandException {
		int start = this.place;
		String digits = this.digits();
		this.isWholeNumber = digits.indexOf('.') < 0;
		try {
			return Double.parseDouble(digits);
		} catch (NumberFormatException e) {
			this.place = start;
			throw this.error("commands.version.parse.number", this.peekPart());
		}
	}

	/** Whether the number that {@link #decimal} has just read had no dot. */
	public boolean isWholeBefore() {
		return this.isWholeNumber;
	}

	public double decimal(final double min, final double max) throws CommandException {
		int start = this.place;
		double number = this.decimal();
		this.checkRange(number, min, max, start);
		return number;
	}

	public int whole() throws CommandException {
		int start = this.place;
		String digits = this.digits();
		try {
			return Integer.parseInt(digits);
		} catch (NumberFormatException e) {
			this.place = start;
			throw this.error("commands.version.parse.whole", this.peekPart());
		}
	}

	public int whole(final int min, final int max) throws CommandException {
		int start = this.place;
		int number = this.whole();
		this.checkRange(number, min, max, start);
		return number;
	}

	/** A number of ticks, or of seconds or days with {@code s} or {@code d} after it. */
	public int time() throws CommandException {
		double number = this.decimal(0.0, Integer.MAX_VALUE);
		int start = this.place;
		String unit = this.word();
		double factor = unit.equals("s") ? TICKS_PER_SECOND : unit.equals("d") ? TICKS_PER_DAY : 1.0;
		if (factor == 1.0 && !unit.isEmpty() && !unit.equals("t")) {
			this.place = start;
			throw this.error("commands.version.tick.invalid_unit");
		}
		return (int) Math.min(Math.round(number * factor), Integer.MAX_VALUE);
	}

	private void checkRange(final double number, final double min, final double max, final int start) throws CommandException {
		if (number < min || number > max) {
			this.place = start;
			throw number < min ? this.error("commands.version.parse.too_small", plain(min), plain(number))
					: this.error("commands.version.parse.too_big", plain(max), plain(number));
		}
	}

	private static String plain(final double number) {
		return number == Math.rint(number) && Math.abs(number) < 1.0E15 ? Long.toString((long) number) : Double.toString(number);
	}

	public boolean flag() throws CommandException {
		int start = this.place;
		this.suggest("true", "false");
		String word = this.word();
		if (!word.equals("true") && !word.equals("false")) {
			this.place = start;
			throw this.error("commands.version.parse.flag", word);
		}
		return word.equals("true");
	}

	/** One of these words. */
	public String choice(final String... words) throws CommandException {
		int start = this.place;
		this.suggest(words);
		String word = this.part();
		for (String expected : words) {
			if (expected.equals(word)) {
				return word;
			}
		}
		this.place = start;
		throw this.error("commands.version.parse.choice", word, String.join(", ", words));
	}

	/** Reads one of these words only if it is next. */
	public boolean isNext(final String word) {
		if (!this.peekPart().equals(word)) {
			return false;
		}
		this.place += word.length();
		return true;
	}

	/** A mistake where the reader is. */
	public CommandException error(final String key, final Object... args) {
		int start = Math.max(0, this.place - SHOWN);
		String before = (start > 0 ? "..." : "") + this.text.substring(start, Math.min(this.place, this.text.length()));
		if (this.sender == null) {
			return new CommandException(key, args);
		}
		return Replies.failure(this.sender, "commands.version.parse.at", ServerTexts.translatable(this.sender, key, args), before);
	}
}
