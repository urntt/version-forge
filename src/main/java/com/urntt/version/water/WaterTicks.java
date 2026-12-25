package com.urntt.version.water;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.BlockPos;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;

/** When the water in blocks flows next, for {@link Waterlogging}. 1.8.9 only lets the block itself do something later. */
public final class WaterTicks {
	/** As for other water. */
	private static final int DELAY = 5;
	/** Only the server's thread changes them. */
	private static final Map<World, Map<BlockPos, Long>> WAITING = new WeakHashMap<>();

	private WaterTicks() {
	}

	public static void schedule(final World world, final BlockPos pos) {
		WAITING.computeIfAbsent(world, key -> new HashMap<>()).putIfAbsent(new BlockPos(pos), world.getTotalWorldTime() + DELAY);
	}

	/** Called when a block next to {@code pos} has changed. */
	public static void onNeighborChanged(final World world, final BlockPos pos) {
		if (world.isBlockLoaded(pos) && Waterlogging.isNoted(world.getChunkFromBlockCoords(pos), pos)) {
			schedule(world, pos);
		}
	}

	/** Called when {@code world} lets its blocks do what they have planned. */
	public static void run(final World world) {
		Map<BlockPos, Long> waiting = WAITING.get(world);
		if (waiting == null || waiting.isEmpty()) {
			return;
		}
		for (Map.Entry<BlockPos, Long> entry : new HashMap<>(waiting).entrySet()) {
			BlockPos pos = entry.getKey();
			if (entry.getValue() <= world.getTotalWorldTime()) {
				waiting.remove(pos);
				// Loaded with those around, as for vanilla's.
				if (world.isAreaLoaded(pos, 1) && Waterlogging.isIn(world, pos)) {
					WaterFlow.flow(world, pos);
				}
			}
		}
	}

	/** The places in {@code chunk} whose water has yet to flow. */
	static int[] waitingIn(final World world, final ChunkCoordIntPair chunk) {
		return WAITING.getOrDefault(world, new HashMap<>()).keySet().stream()
				.filter(pos -> pos.getX() >> 4 == chunk.chunkXPos && pos.getZ() >> 4 == chunk.chunkZPos)
				.mapToInt(ChunkPlaces::index).toArray();
	}
}
