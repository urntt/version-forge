package com.urntt.version.water;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.BlockPos;
import org.junit.jupiter.api.Test;

class ChunkPlacesTest {
	@Test
	void eachPlaceInAChunkHasItsOwnNumber() {
		for (BlockPos pos : new BlockPos[] {new BlockPos(0, 0, 0), new BlockPos(-1, 255, -16), new BlockPos(-17, 64, 31), new BlockPos(1000, 3, -1000),
				new BlockPos(-5, -1, 7), new BlockPos(9, -64, -9), new BlockPos(2, 319, 2)}) {
			assertEquals(pos, ChunkPlaces.position(pos.getX() >> 4, pos.getZ() >> 4, ChunkPlaces.index(pos)));
		}
	}

	@Test
	void lowerPlacesComeFirst() {
		assertTrue(ChunkPlaces.index(new BlockPos(15, 10, 15)) < ChunkPlaces.index(new BlockPos(0, 11, 0)));
		assertTrue(ChunkPlaces.index(new BlockPos(15, -2, 15)) < ChunkPlaces.index(new BlockPos(0, -1, 0)));
	}
}
