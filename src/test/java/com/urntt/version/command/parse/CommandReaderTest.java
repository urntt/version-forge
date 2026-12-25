package com.urntt.version.command.parse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.command.CommandException;
import org.junit.jupiter.api.Test;

class CommandReaderTest {
	private static CommandReader reader(final String text) {
		return new CommandReader(null, text);
	}

	@Test
	void partsAreDividedBySpaces() throws CommandException {
		CommandReader reader = reader("one  2 \"three 3\" 4.5");
		assertTrue(reader.hasNextPart());
		assertEquals("one", reader.word());
		reader.nextPart();
		assertEquals(2, reader.whole());
		reader.nextPart();
		assertEquals("three 3", reader.string());
		assertTrue(reader.hasNextPart());
		assertEquals(4.5, reader.decimal());
		assertFalse(reader.hasNextPart());
		assertThrows(CommandException.class, reader::nextPart);
		reader.end();
		assertFalse(reader("").hasNextPart());
	}

	@Test
	void nothingMayBeLeft() {
		assertThrows(CommandException.class, () -> {
			CommandReader reader = reader("1 2");
			reader.whole();
			reader.end();
		});
		assertThrows(CommandException.class, () -> {
			CommandReader reader = reader("1x");
			reader.whole();
			reader.nextPart();
		});
	}

	@Test
	void numbersHaveLimits() throws CommandException {
		assertEquals(3, reader("3").whole(1, 3));
		assertThrows(CommandException.class, () -> reader("4").whole(1, 3));
		assertThrows(CommandException.class, () -> reader("1.5").whole());
		assertThrows(CommandException.class, () -> reader("99999999999").whole());
		assertThrows(CommandException.class, () -> reader("a").decimal());
	}

	@Test
	void timeHasUnits() throws CommandException {
		assertEquals(7, reader("7").time());
		assertEquals(7, reader("7t").time());
		assertEquals(30, reader("1.5s").time());
		assertEquals(48000, reader("2d").time());
		assertThrows(CommandException.class, () -> reader("2h").time());
	}

	@Test
	void choicesAreWholeWords() throws CommandException {
		assertEquals("add", reader("add 1").choice("add", "remove"));
		assertThrows(CommandException.class, () -> reader("adds 1").choice("add", "remove"));
		assertTrue(reader("true").flag());
		assertFalse(reader("false").flag());
		assertThrows(CommandException.class, () -> reader("yes").flag());
	}
}
