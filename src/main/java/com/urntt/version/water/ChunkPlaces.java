package com.urntt.version.water;

import net.minecraft.util.BlockPos;

/** Numbers for the places in a chunk, those further down first. */
public final class ChunkPlaces {
	private static final int CHUNK_BITS = 4;
	private static final int CHUNK_MASK = 15;

	private ChunkPlaces() {
	}

	public static int index(final BlockPos pos) {
		return (pos.getY() << CHUNK_BITS | pos.getZ() & CHUNK_MASK) << CHUNK_BITS | pos.getX() & CHUNK_MASK;
	}

	public static BlockPos position(final int chunkX, final int chunkZ, final int index) {
		return new BlockPos((chunkX << CHUNK_BITS) + (index & CHUNK_MASK), index >> 2 * CHUNK_BITS,
				(chunkZ << CHUNK_BITS) + (index >> CHUNK_BITS & CHUNK_MASK));
	}
}
