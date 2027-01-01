package com.urntt.version.client.assets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.apache.commons.io.IOUtils;
import org.junit.jupiter.api.Test;

/** Checks the list of the texts of 1.8.9 that have names in the newer release. */
class NewerNamesTest {
	private static final String OLDER_TEXTS = "/assets/minecraft/lang/en_US.lang";

	private static JsonObject names() throws IOException {
		try (Reader reader = new InputStreamReader(NewerNamesTest.class.getResourceAsStream("/assets/version/newer_assets/names.json"), StandardCharsets.UTF_8)) {
			return new JsonParser().parse(reader).getAsJsonObject();
		}
	}

	/** A name for a key that 1.8.9 does not use would never show. */
	@Test
	void everyNameTakesThePlaceOfATextOf1_8_9() throws IOException {
		Set<String> older = new HashSet<>();
		try (InputStream stream = NewerNamesTest.class.getResourceAsStream(OLDER_TEXTS)) {
			assertNotNull(stream, "1.8.9's texts are not there");
			for (String line : IOUtils.readLines(stream, StandardCharsets.UTF_8)) {
				older.add(line.split("=", 2)[0]);
			}
		}
		Set<String> unknown = new TreeSet<>();
		int count = 0;
		for (Map.Entry<String, JsonElement> name : names().getAsJsonObject("translations").entrySet()) {
			count++;
			if (!older.contains(name.getKey())) {
				unknown.add(name.getKey());
			}
		}
		assertEquals(Collections.emptySet(), unknown);
		assertTrue(count > 600, "only " + count + " names");
	}
}
