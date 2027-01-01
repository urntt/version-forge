package com.urntt.version.client.start;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class DarkStartTest {
	@Test
	void onlyASavedOptionMakesItDark(@TempDir final Path directory) throws IOException {
		Path file = directory.resolve("version.json");
		assertFalse(DarkStart.read(file), "without a file");
		assertTrue(read(file, "{\"enabled\": true, \"darkStart\": true}"));
		assertFalse(read(file, "{\"darkStart\": false}"));
		for (String other : new String[] {"", "{", "{}", "[]", "null", "{\"darkStart\": null}", "{\"darkStart\": {}}", "{\"darkStart\": \"perhaps\"}"}) {
			assertFalse(read(file, other), other);
		}
	}

	private static boolean read(final Path file, final String settings) throws IOException {
		Files.write(file, settings.getBytes(StandardCharsets.UTF_8));
		return DarkStart.read(file);
	}

	@Test
	void theLogoIsWhiteWhereItWasNot() {
		assertEquals(0xFF000000, DarkStart.monochrome(0xFFFFFFFF), "the background");
		assertEquals(0xFFFFFFFF, DarkStart.monochrome(0xFF000000), "the black letters");
		assertEquals(0xFFFFFFFF, DarkStart.monochrome(0xFFFF0000), "the red ones");
		assertEquals(0xFF808080, DarkStart.monochrome(0xFFFF7F7F), "an edge between red and white");
	}
}
