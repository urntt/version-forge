package com.urntt.version.water;

import com.urntt.version.block.ChangedBlocks;
import com.urntt.version.network.VersionNetworking;
import com.urntt.version.network.WaterPayload;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.world.ChunkWatchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Saves the water in blocks and tells clients about it, for {@link Waterlogging}. */
public final class WaterEvents {
	private static final String SAVED = "VersionWater";
	private static final String SAVED_FLOWING = "VersionFlowingWater";
	private static final ChangedBlocks CHANGED = new ChangedBlocks();

	static void onChanged(final World world, final BlockPos pos) {
		CHANGED.add(world, pos);
	}

	@SubscribeEvent
	public void onSaved(final ChunkDataEvent.Save event) {
		int[] places = ((WateredChunk) event.getChunk()).version$water();
		if (places.length > 0) {
			event.getData().setIntArray(SAVED, places);
			event.getData().setIntArray(SAVED_FLOWING, WaterTicks.waitingIn(event.world, event.getChunk().getChunkCoordIntPair()));
		}
	}

	@SubscribeEvent
	public void onLoaded(final ChunkDataEvent.Load event) {
		NBTTagCompound data = event.getData();
		int[] places = data.getIntArray(SAVED);
		if (places.length > 0) {
			Arrays.sort(places);
			((WateredChunk) event.getChunk()).version$setWater(places);
			for (int index : data.getIntArray(SAVED_FLOWING)) {
				WaterTicks.schedule(event.world, position(event.getChunk(), index));
			}
		}
	}

	private static BlockPos position(final Chunk chunk, final int index) {
		return ChunkPlaces.position(chunk.xPosition, chunk.zPosition, index);
	}

	/** The client has just learned of the chunk. */
	@SubscribeEvent
	public void onChunkSent(final ChunkWatchEvent.Watch event) {
		Chunk chunk = event.player.worldObj.getChunkFromChunkCoords(event.chunk.chunkXPos, event.chunk.chunkZPos);
		int[] water = ((WateredChunk) chunk).version$water();
		if (water.length > 0) {
			Map<BlockPos, Boolean> places = new HashMap<>();
			for (int index : water) {
				places.put(position(chunk, index), true);
			}
			VersionNetworking.sendWater(event.player, new WaterPayload(places));
		}
	}

	@SubscribeEvent
	public void onWorldTick(final TickEvent.WorldTickEvent event) {
		CHANGED.tell(event, (player, changed) -> {
			Map<BlockPos, Boolean> places = new HashMap<>();
			changed.forEach(pos -> places.put(pos, Waterlogging.isNoted(event.world.getChunkFromBlockCoords(pos), pos)));
			VersionNetworking.sendWater(player, new WaterPayload(places));
		});
	}
}
