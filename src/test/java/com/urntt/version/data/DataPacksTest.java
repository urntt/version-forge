package com.urntt.version.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class DataPacksTest {
	@Test
	void theKindIsPartOfThePath() {
		assertEquals("a:b", String.valueOf(DataPacks.name("data/a/function/b.mcfunction", "function", ".mcfunction")));
		assertEquals("a:b/c", String.valueOf(DataPacks.name("data/a/functions/b/c.mcfunction", "function", ".mcfunction")));
		assertEquals("a:b/c", String.valueOf(DataPacks.name("data/a/tags/function/b/c.json", "tags/function", ".json")));
		assertEquals("a:b", String.valueOf(DataPacks.name("data/a/tags/functions/b.json", "tags/function", ".json")));
	}

	@Test
	void otherFilesAreLeftOut() {
		assertNull(DataPacks.name("data/a/tags/function/b.json", "function", ".json"));
		assertNull(DataPacks.name("data/a/function/b.txt", "function", ".mcfunction"));
		assertNull(DataPacks.name("assets/a/function/b.mcfunction", "function", ".mcfunction"));
		assertNull(DataPacks.name("data/a/b.mcfunction", "function", ".mcfunction"));
		assertNull(DataPacks.name("pack.mcmeta", "function", ".mcmeta"));
	}
}
