package com.urntt.version.gametest;

import java.util.Arrays;
import java.util.function.IntPredicate;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

/** Lets the client take the 9 chunks around the origin for other biomes. */
final class Biomes {
	private static final int CHUNKS = 3;

	private final World world;
	private final byte[][] real = new byte[CHUNKS * CHUNKS][];

	Biomes(final World world) {
		this.world = world;
		for (int i = 0; i < this.real.length; i++) {
			this.real[i] = world.getChunkFromChunkCoords(i / CHUNKS - 1, i % CHUNKS - 1).getBiomeArray().clone();
		}
	}

	/** @param isThere tells for the x of a chunk whether it gets the biome */
	void set(final BiomeGenBase biome, final IntPredicate isThere) {
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				if (isThere.test(x)) {
					Arrays.fill(this.world.getChunkFromChunkCoords(x, z).getBiomeArray(), (byte) biome.biomeID);
				}
			}
		}
	}

	void restore() {
		for (int i = 0; i < this.real.length; i++) {
			this.world.getChunkFromChunkCoords(i / CHUNKS - 1, i % CHUNKS - 1).setBiomeArray(this.real[i].clone());
		}
	}
}
