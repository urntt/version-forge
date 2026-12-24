package com.urntt.version.block;

import com.urntt.version.network.ChestsPayload;
import com.urntt.version.network.VersionNetworking;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.ChunkWatchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Tells clients which chests go together. */
public final class ChestPairEvents {
	/** Where chests go with others since the last tick of the worlds. Only the server's thread changes them. */
	private static final Map<World, Set<BlockPos>> CHANGED = new WeakHashMap<>();

	static void onChanged(final World world, final BlockPos pos) {
		CHANGED.computeIfAbsent(world, key -> new LinkedHashSet<>()).add(pos);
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

	/** By now clients have learned of new chests. */
	@SubscribeEvent
	public void onWorldTick(final TickEvent.WorldTickEvent event) {
		if (event.phase != TickEvent.Phase.END || !(event.world instanceof WorldServer)) {
			return;
		}
		Set<BlockPos> changed = CHANGED.remove(event.world);
		if (changed == null) {
			return;
		}
		for (EntityPlayer player : event.world.playerEntities) {
			Map<BlockPos, Integer> partners = new HashMap<>();
			for (BlockPos pos : changed) {
				if (((WorldServer) event.world).getPlayerManager().isPlayerWatchingChunk((EntityPlayerMP) player, pos.getX() >> 4, pos.getZ() >> 4)) {
					partners.put(pos, ChestPairs.note(event.world, pos));
				}
			}
			if (!partners.isEmpty()) {
				VersionNetworking.sendChests((EntityPlayerMP) player, new ChestsPayload(partners));
			}
		}
	}
}
