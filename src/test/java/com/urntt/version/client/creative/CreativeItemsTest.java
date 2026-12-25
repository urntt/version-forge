package com.urntt.version.client.creative;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.Test;

class CreativeItemsTest {
	private static final int COLUMNS = 6;

	@Test
	void eachPageHasAListWithoutRepetitions() {
		for (CreativeCategory category : CreativeCategory.values()) {
			List<String> names = CreativeItems.list(category);
			assertEquals(category == CreativeCategory.HOTBARS, names.isEmpty(), category.id());
			assertEquals(names.size(), new HashSet<>(names).size(), category.id());
		}
	}

	@Test
	void eachPageHasItsOwnPlaceAndName() throws Exception {
		HashSet<Integer> places = new HashSet<>();
		for (String language : new String[] {"en_US", "zh_CN"}) {
			Properties names = new Properties();
			names.load(CreativeItemsTest.class.getResourceAsStream("/assets/version/lang/" + language + ".lang"));
			for (CreativeCategory category : CreativeCategory.values()) {
				assertTrue(names.containsKey("itemGroup.version." + category.id()), category.id());
				places.add(category.column() + (category.isTop() ? 0 : COLUMNS));
			}
		}
		assertEquals(CreativeCategory.values().length, places.size());
	}
}
