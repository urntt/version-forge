package com.urntt.version.command.form;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class VanillaArgumentsTest {
	private static void assertJoined(final String command, final String... args) {
		assertArrayEquals(args, VanillaArguments.join(command.split(" ")));
	}

	@Test
	void selectorsAreOneArgument() {
		assertJoined("tp @e[type=pig, limit=1] ~ ~ ~", "tp", "@e[type=pig, limit=1]", "~", "~", "~");
		assertJoined("@a[name=\"a ] b\", nbt={a: [1, 2]}] x", "@a[name=\"a ] b\", nbt={a: [1, 2]}]", "x");
		assertJoined("say @e[type=pig and more", "say", "@e[type=pig", "and", "more");
		assertJoined("say [a b] @p c", "say", "[a", "b]", "@p", "c");
	}

	@Test
	void numbersHaveADot() {
		assertEquals("3.0", VanillaArguments.plain(3.0));
		assertEquals("-0.25", VanillaArguments.plain(-0.25));
		assertEquals("0.00000012", VanillaArguments.plain(1.2E-7));
		assertEquals("30000000.0", VanillaArguments.plain(3.0E7));
	}
}
