package com.urntt.version.water;

import com.urntt.version.feature.Features;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

/**
 * Works out the light of the chunks around players again whose light was made with the other version of {@link
 * Features#WATER_LIGHT}: after the version has changed, or because they were saved or sent with it. That takes some
 * milliseconds for each chunk, so it goes on over many ticks.
 */
public final class Relighting {
	/** How often to look for such chunks while there are none. */
	private static final int SEARCH_TICKS = 20;
	private static final int CHUNK_BITS = 4;

	private final World world;
	private final Deque<Chunk> waiting = new ArrayDeque<>();
	private ChunkRelight current;
	private int ticks;

	public Relighting(final World world) {
		this.world = world;
	}

	public World world() {
		return this.world;
	}

	/** Spends up to about {@code nanos} on the chunks up to {@code reach} chunks away from players. */
	public void tick(final int reach, final long nanos) {
		if (this.current == null && this.waiting.isEmpty()) {
			if (this.ticks++ % SEARCH_TICKS != 0) {
				return;
			}
			this.search(reach);
		}
		long end = System.nanoTime() + nanos;
		do {
			if (this.current == null || !this.current.isPossible()) {
				this.current = this.next();
				if (this.current == null) {
					return;
				}
			}
			if (this.current.step()) {
				this.current = null;
			}
		} while (System.nanoTime() < end);
	}

	private ChunkRelight next() {
		boolean isNewer = WaterLight.isNewer(this.world);
		Chunk chunk;
		while ((chunk = this.waiting.poll()) != null) {
			if (((LitChunk) chunk).version$hasNewerLight() != isNewer) {
				ChunkRelight relight = new ChunkRelight(this.world, chunk, isNewer);
				if (relight.isPossible()) {
					return relight;
				}
			}
		}
		return null;
	}

	/** Finds the chunks to do, the nearest ones first. */
	private void search(final int reach) {
		boolean isNewer = WaterLight.isNewer(this.world);
		List<Chunk> found = new ArrayList<>();
		for (EntityPlayer player : this.world.playerEntities) {
			int playerX = (int) Math.floor(player.posX) >> CHUNK_BITS;
			int playerZ = (int) Math.floor(player.posZ) >> CHUNK_BITS;
			List<Chunk> around = new ArrayList<>();
			for (int x = playerX - reach; x <= playerX + reach; x++) {
				for (int z = playerZ - reach; z <= playerZ + reach; z++) {
					if (this.world.getChunkProvider().chunkExists(x, z)) {
						Chunk chunk = this.world.getChunkFromChunkCoords(x, z);
						if (!chunk.isEmpty() && ((LitChunk) chunk).version$hasNewerLight() != isNewer && ChunkRelight.isPossible(this.world, chunk)) {
							around.add(chunk);
						}
					}
				}
			}
			around.sort(Comparator.comparingInt(chunk -> Math.max(Math.abs(chunk.xPosition - playerX), Math.abs(chunk.zPosition - playerZ))));
			found.addAll(around);
		}
		this.waiting.addAll(found);
	}
}
