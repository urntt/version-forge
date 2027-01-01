package com.urntt.version.gamerule;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;

/**
 * Who no chunks are loaded or made for, because they only watch and {@link NewerGameRule#SPECTATORS_GENERATE_CHUNKS} is off
 * ({@code ChunkMap.skipPlayer}). They still see the chunks that are there for others.
 */
public final class SpectatorChunks {
	/** Those that the chunks know of. Used on the server's thread only. */
	private static final Set<EntityPlayerMP> IGNORED = Collections.newSetFromMap(new WeakHashMap<>());

	/** False while one of them moves on the server's thread. */
	private static boolean isLoading = true;

	private SpectatorChunks() {
	}

	/** Whether {@code player} should be ignored now. */
	public static boolean applies(final EntityPlayer player) {
		return player.isSpectator() && !NewerGameRule.SPECTATORS_GENERATE_CHUNKS.isOn(player.worldObj);
	}

	/** Returns whether that is new. */
	public static boolean update(final EntityPlayerMP player) {
		return applies(player) ? IGNORED.add(player) : IGNORED.remove(player);
	}

	public static void forget(final EntityPlayerMP player) {
		IGNORED.remove(player);
	}

	public static boolean isIgnored(final EntityPlayer player) {
		return IGNORED.contains(player);
	}

	public static boolean isAnyoneIgnored() {
		return !IGNORED.isEmpty();
	}

	/** Runs {@code action}, which loads no chunks if {@code player} is ignored. */
	public static void withoutLoading(final EntityPlayerMP player, final Runnable action) {
		isLoading = !isIgnored(player);
		try {
			action.run();
		} finally {
			isLoading = true;
		}
	}

	/** Whether the game may load the chunks that it looks at now. */
	public static boolean isLoading() {
		return isLoading;
	}

	/** Takes the ignored players out of a chunk that is unloaded, and returns the other {@code entities} in it. */
	public static Collection<Entity> leave(final Collection<Entity> entities) {
		if (!isAnyoneIgnored()) {
			return entities;
		}
		List<Entity> others = new ArrayList<>();
		for (Entity entity : entities) {
			if (entity instanceof EntityPlayerMP && isIgnored((EntityPlayerMP) entity)) {
				entity.addedToChunk = false;
			} else {
				others.add(entity);
			}
		}
		return others;
	}

	/** Whether the chunk is there without any players, as around the spawn, or because of another mod or {@code /forceload}. */
	public static boolean isKept(final World world, final int x, final int z) {
		return world.getPersistentChunks().containsKey(new ChunkCoordIntPair(x, z)) || world.provider.canRespawnHere() && world.isSpawnChunk(x, z);
	}

	/** One of the chunks that players see. */
	public interface WatchedChunk {
		/** Whether only ignored players see it, so that it is not loaded for them. */
		boolean version$isWaiting();

		/** Called when a player who sees it starts or stops being ignored. */
		void version$update();
	}

	/** All of them in a world. */
	public interface WatchedChunks {
		/** Puts back a chunk that the game has forgotten because nobody saw it any more. */
		void version$keep(ChunkCoordIntPair place, WatchedChunk chunk);
	}
}
