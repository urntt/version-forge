package com.urntt.version.advancement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.TimeZone;
import org.junit.jupiter.api.Test;

class ProgressTest {
	/** Needs {@code a}, and {@code b} or {@code c}. */
	private final Advancement advancement = Samples.advancement("test", null, null,
			Arrays.asList(Collections.singleton("a"), new HashSet<>(Arrays.asList("b", "c"))));

	@Test
	void eachRequirementHasToBeMet() {
		Progress progress = new Progress();
		assertTrue(progress.grant(this.advancement, "a"));
		assertFalse(progress.grant(this.advancement, "a"));
		assertFalse(progress.grant(this.advancement, "d"));
		assertEquals(1, progress.metCount(this.advancement));
		assertFalse(progress.isDone(this.advancement));
		assertTrue(progress.grant(this.advancement, "c"));
		assertTrue(progress.isDone(this.advancement));
		assertTrue(progress.grant(this.advancement, "b"));
		assertEquals(2, progress.metCount(this.advancement));
		assertTrue(progress.revoke(this.advancement, "b"));
		assertTrue(progress.isDone(this.advancement));
		assertTrue(progress.revoke(this.advancement, "c"));
		assertFalse(progress.revoke(this.advancement, "c"));
		assertFalse(progress.isDone(this.advancement));
		assertTrue(progress.hasAny(this.advancement));
		assertTrue(progress.revoke(this.advancement, "a"));
		assertFalse(progress.hasAny(this.advancement));
	}

	@Test
	void theFileLooksAsInNewerVersions() {
		TimeZone zone = TimeZone.getDefault();
		TimeZone.setDefault(TimeZone.getTimeZone("GMT+1"));
		try {
			String file = "{\"minecraft:other\":{\"criteria\":{\"x\":\"2020-01-02 03:04:05 +0100\"},\"done\":false},"
					+ "\"minecraft:test\":{\"criteria\":{\"a\":\"2020-01-02 03:04:05 +0100\",\"b\":\"2020-01-02 03:04:05 +0100\"},\"done\":true}}";
			Progress progress = Progress.read(new JsonParser().parse(file));
			progress.follow(this.tree());
			assertTrue(progress.isDone(this.advancement));
			assertEquals(file, progress.write().toString());
		} finally {
			TimeZone.setDefault(zone);
		}
	}

	@Test
	void unreadablePartsAreLeftOut() {
		Progress progress = Progress.read(new JsonParser().parse("{\"DataVersion\": 1343, \"minecraft:test\": {\"criteria\": {\"a\": \"?\", \"d\": \"?\"}}}"));
		progress.follow(this.tree());
		assertTrue(progress.isMet(this.advancement, "a"));
		assertFalse(progress.isMet(this.advancement, "d"));
		assertThrows(JsonParseException.class, () -> Progress.read(new JsonParser().parse("[]")));
	}

	private AdvancementTree tree() {
		return AdvancementTree.grow(new HashMap<>(Collections.singletonMap(this.advancement.id(), this.advancement)));
	}
}
