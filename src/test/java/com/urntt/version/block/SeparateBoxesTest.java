package com.urntt.version.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.util.AxisAlignedBB;
import org.junit.jupiter.api.Test;

final class SeparateBoxesTest {
	private static final AxisAlignedBB POST = box(6, 0, 6, 10, 16, 10);
	private static final AxisAlignedBB NORTH = box(6, 0, 0, 10, 16, 8);
	private static final AxisAlignedBB EAST = box(8, 0, 6, 16, 16, 10);

	private static AxisAlignedBB box(final double minX, final double minY, final double minZ, final double maxX, final double maxY,
			final double maxZ) {
		return new AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ);
	}

	private static List<String> separate(final AxisAlignedBB... boxes) {
		return SeparateBoxes.of(Arrays.asList(boxes)).stream().map(SeparateBoxesTest::describe).collect(Collectors.toList());
	}

	private static String describe(final AxisAlignedBB box) {
		return String.format("%.0f %.0f %.0f to %.0f %.0f %.0f", box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
	}

	@Test
	void keepsOneBox() {
		assertEquals(Collections.singletonList("6 0 6 to 10 16 10"), separate(POST));
		assertEquals(Collections.emptyList(), separate());
	}

	@Test
	void joinsWhatOverlapsAlongZ() {
		assertEquals(Collections.singletonList("6 0 0 to 10 16 10"), separate(POST, NORTH));
	}

	/** The longest box along z comes first, and what is left of the other one after it. */
	@Test
	void takesCornersApart() {
		assertEquals(Arrays.asList("6 0 0 to 10 16 10", "10 0 6 to 16 16 10"), separate(POST, EAST, NORTH));
	}

	@Test
	void beginsAtTheBottom() {
		assertEquals(Arrays.asList("0 0 0 to 16 8 16", "0 8 0 to 16 16 8"), separate(box(0, 8, 0, 16, 16, 8), box(0, 0, 0, 16, 8, 16)));
	}

	@Test
	void joinsUpwards() {
		assertEquals(Collections.singletonList("0 0 0 to 16 16 16"), separate(box(0, 8, 0, 16, 16, 16), box(0, 0, 0, 16, 8, 16)));
	}
}
