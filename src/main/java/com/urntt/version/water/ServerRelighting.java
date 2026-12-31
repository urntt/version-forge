package com.urntt.version.water;

import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.IWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeModContainer;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** {@link Relighting} on the server, which saves which light its chunks have and tells players of the changes. */
public final class ServerRelighting {
	private static final String SAVED = "VersionWaterLight";
	/** A tick has 50 milliseconds. */
	private static final long NANOS_PER_TICK = 10_000_000L;

	private final Map<World, Watched> worlds = new HashMap<>();

	@SubscribeEvent
	public void onSaved(final ChunkDataEvent.Save event) {
		if (((LitChunk) event.getChunk()).version$hasNewerLight()) {
			event.getData().setBoolean(SAVED, true);
		}
	}

	@SubscribeEvent
	public void onLoaded(final ChunkDataEvent.Load event) {
		((LitChunk) event.getChunk()).version$setNewerLight(event.getData().getBoolean(SAVED));
	}

	@SubscribeEvent
	public void onWorldTick(final TickEvent.WorldTickEvent event) {
		if (event.phase == TickEvent.Phase.END && event.world instanceof WorldServer) {
			this.worlds.computeIfAbsent(event.world, Watched::new).tick((WorldServer) event.world);
		}
	}

	@SubscribeEvent
	public void onWorldUnload(final WorldEvent.Unload event) {
		this.worlds.remove(event.world);
	}

	/** Notes where light changes. */
	private static final class Watched implements IWorldAccess {
		private static final int CHUNK_BITS = 4;
		private static final int CHUNK_SIZE = 1 << CHUNK_BITS;
		/** So that sections below 0, which another mod may add, have a place, too. */
		private static final int LOWEST_SECTION = -64;

		private final Relighting relighting;
		private final Map<ChunkCoordIntPair, BitSet> changed = new HashMap<>();
		private boolean isWatching;

		private Watched(final World world) {
			this.relighting = new Relighting(world);
			world.addWorldAccess(this);
		}

		private void tick(final WorldServer world) {
			this.isWatching = true;
			this.relighting.tick(world.getMinecraftServer().getConfigurationManager().getViewDistance(), NANOS_PER_TICK);
			this.isWatching = false;
			this.changed.forEach((chunk, sections) -> tell(world, chunk, sections));
			this.changed.clear();
		}

		/** The game sends whole sections, with their light, once enough of their blocks have changed. */
		private static void tell(final WorldServer world, final ChunkCoordIntPair chunk, final BitSet changed) {
			int[] sections = changed.stream().toArray();
			int count = Math.max(ForgeModContainer.clumpingThreshold, sections.length);
			for (int i = 0; i < count; i++) {
				int section = sections[i % sections.length] + LOWEST_SECTION;
				int place = i / sections.length;
				world.getPlayerManager().markBlockForUpdate(new BlockPos((chunk.chunkXPos << CHUNK_BITS) + place % CHUNK_SIZE,
						section << CHUNK_BITS, (chunk.chunkZPos << CHUNK_BITS) + place / CHUNK_SIZE % CHUNK_SIZE));
			}
		}

		@Override
		public void notifyLightSet(final BlockPos pos) {
			if (this.isWatching) {
				this.changed.computeIfAbsent(new ChunkCoordIntPair(pos.getX() >> CHUNK_BITS, pos.getZ() >> CHUNK_BITS), chunk -> new BitSet())
						.set((pos.getY() >> CHUNK_BITS) - LOWEST_SECTION);
			}
		}

		@Override
		public void markBlockForUpdate(final BlockPos pos) {
		}

		@Override
		public void markBlockRangeForRenderUpdate(final int x1, final int y1, final int z1, final int x2, final int y2, final int z2) {
		}

		@Override
		public void playSound(final String name, final double x, final double y, final double z, final float volume, final float pitch) {
		}

		@Override
		public void playSoundToNearExcept(final EntityPlayer except, final String name, final double x, final double y, final double z,
				final float volume, final float pitch) {
		}

		@Override
		public void spawnParticle(final int id, final boolean isAlwaysSeen, final double x, final double y, final double z, final double motionX,
				final double motionY, final double motionZ, final int... arguments) {
		}

		@Override
		public void onEntityAdded(final Entity entity) {
		}

		@Override
		public void onEntityRemoved(final Entity entity) {
		}

		@Override
		public void playRecord(final String name, final BlockPos pos) {
		}

		@Override
		public void broadcastSound(final int id, final BlockPos pos, final int data) {
		}

		@Override
		public void playAuxSFX(final EntityPlayer player, final int id, final BlockPos pos, final int data) {
		}

		@Override
		public void sendBlockBreakProgress(final int breaker, final BlockPos pos, final int progress) {
		}
	}
}
