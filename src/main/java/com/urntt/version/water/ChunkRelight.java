package com.urntt.version.water;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/**
 * Works out the light of one chunk again after {@link WaterLight} has changed. Whatever light changes with it depends on a block
 * of water or ice, so the game only has to look at those, from the top down.
 */
final class ChunkRelight {
	private static final int SIZE = 16;
	/** From the middle of a chunk, everything that the light of its blocks reaches. */
	private static final int REACH = 25;

	private final World world;
	private final Chunk chunk;
	private final boolean isNewer;
	private final List<ExtendedBlockStorage> sections = new ArrayList<>();
	private int layer = SIZE - 1;

	ChunkRelight(final World world, final Chunk chunk, final boolean isNewer) {
		this.world = world;
		this.chunk = chunk;
		this.isNewer = isNewer;
		for (ExtendedBlockStorage section : chunk.getBlockStorageArray()) {
			if (section != null && !section.isEmpty()) {
				this.sections.add(section);
			}
		}
		this.sections.sort(Comparator.comparingInt(ExtendedBlockStorage::getYLocation).reversed());
	}

	/** Whether the game can work out light in all of {@code chunk}, for which it needs those around it. */
	static boolean isPossible(final World world, final Chunk chunk) {
		return world.isAreaLoaded(new BlockPos(chunk.xPosition * SIZE + SIZE / 2, 0, chunk.zPosition * SIZE + SIZE / 2), REACH, false);
	}

	/** Whether this still makes sense: the chunk may have gone, or the version changed again. */
	boolean isPossible() {
		return this.isNewer == WaterLight.isNewer(this.world) && isPossible(this.world, this.chunk)
				&& this.world.getChunkFromChunkCoords(this.chunk.xPosition, this.chunk.zPosition) == this.chunk;
	}

	/** Looks at one layer of blocks. Returns whether that was the last one. */
	boolean step() {
		if (this.sections.isEmpty()) {
			return this.finish();
		}
		ExtendedBlockStorage section = this.sections.get(0);
		boolean hasSky = !this.world.provider.getHasNoSky();
		for (int column = 0; column < SIZE * SIZE; column++) {
			int x = column % SIZE;
			int z = column / SIZE;
			if (WaterLight.isDim(section.getBlockByExtId(x, this.layer, z))) {
				BlockPos pos = new BlockPos(this.chunk.xPosition * SIZE + x, section.getYLocation() + this.layer, this.chunk.zPosition * SIZE + z);
				if (hasSky) {
					this.world.checkLightFor(EnumSkyBlock.SKY, pos);
				}
				this.world.checkLightFor(EnumSkyBlock.BLOCK, pos);
			}
		}
		this.layer--;
		if (this.layer < 0) {
			this.sections.remove(0);
			this.layer = SIZE - 1;
		}
		return this.sections.isEmpty() && this.finish();
	}

	private boolean finish() {
		((LitChunk) this.chunk).version$setNewerLight(this.isNewer);
		this.chunk.setChunkModified();
		return true;
	}
}
