package com.urntt.version.block;

import com.urntt.version.network.ChestsPayload;
import com.urntt.version.network.VersionNetworking;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.ChunkWatchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Tells clients which chests go together. */
public final class ChestPairEvents {
	private static final ChangedBlocks CHANGED = new ChangedBlocks();

	static void onChanged(final World world, final BlockPos pos) {
		CHANGED.add(world, pos);
	}

	/** The client has just learned of the chunk. */
	@SubscribeEvent
	public void onChunkSent(final ChunkWatchEvent.Watch event) {
		Chunk chunk = event.player.worldObj.getChunkFromChunkCoords(event.chunk.chunkXPos, event.chunk.chunkZPos);
		Map<BlockPos, Integer> partners = new HashMap<>();
		for (Map.Entry<BlockPos, TileEntity> entity : chunk.getTileEntityMap().entrySet()) {
			if (entity.getValue() instanceof PairedChest) {
				int partner = ((PairedChest) entity.getValue()).version$partner();
				if (partner != ChestPairs.UNKNOWN) {
					partners.put(entity.getKey(), partner);
				}
			}
		}
		if (!partners.isEmpty()) {
			VersionNetworking.sendChests(event.player, new ChestsPayload(partners));
		}
	}

	@SubscribeEvent
	public void onWorldTick(final TickEvent.WorldTickEvent event) {
		CHANGED.tell(event, (player, changed) -> {
			Map<BlockPos, Integer> partners = new HashMap<>();
			changed.forEach(pos -> partners.put(pos, ChestPairs.note(event.world, pos)));
			VersionNetworking.sendChests(player, new ChestsPayload(partners));
		});
	}
}
