package com.urntt.version.world;

import com.urntt.version.VersionMod;
import com.urntt.version.gamerule.SpectatorChunks;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;

/**
 * 26.4.1's simulation distance, which the player whose world this is chooses ({@code DistanceManager}): entities move up to
 * so many chunks around the players, and blocks one chunk further. What 1.8.9 lets go on without players does so here, too:
 * the chunks around the spawn and those that another mod keeps loaded.
 */
public final class SimulationDistance {
	/** As far as 1.8.9 does: wherever chunks are loaded. */
	public static final int UNLIMITED = Integer.MAX_VALUE;

	private SimulationDistance() {
	}

	/** Whether there is a limit in {@code world}. */
	private static boolean isLimited(final World world) {
		return !world.isRemote && VersionMod.proxy.simulationDistance() != UNLIMITED;
	}

	public static boolean runsEntitiesAt(final World world, final double x, final double z) {
		return !isLimited(world) || goesOn(world, MathHelper.floor_double(x) >> 4, MathHelper.floor_double(z) >> 4, VersionMod.proxy.simulationDistance());
	}

	public static boolean runsEntitiesIn(final World world, final ChunkCoordIntPair chunk) {
		return !isLimited(world) || goesOn(world, chunk.chunkXPos, chunk.chunkZPos, VersionMod.proxy.simulationDistance());
	}

	public static boolean runsBlockAt(final World world, final BlockPos pos) {
		return !isLimited(world) || goesOn(world, pos.getX() >> 4, pos.getZ() >> 4, blocks());
	}

	/** How many of the {@code chunks} around a player grow grass and do what else happens to blocks by chance. */
	public static int limitChunks(final int chunks) {
		return VersionMod.proxy.simulationDistance() == UNLIMITED ? chunks : Math.min(chunks, blocks());
	}

	private static int blocks() {
		return VersionMod.proxy.simulationDistance() + 1;
	}

	private static boolean goesOn(final World world, final int x, final int z, final int distance) {
		for (EntityPlayer player : world.playerEntities) {
			int awayX = Math.abs((MathHelper.floor_double(player.posX) >> 4) - x);
			int awayZ = Math.abs((MathHelper.floor_double(player.posZ) >> 4) - z);
			if (Math.max(awayX, awayZ) <= distance && !SpectatorChunks.isIgnored(player)) {
				return true;
			}
		}
		return world.provider.canRespawnHere() && world.isSpawnChunk(x, z) || world.getPersistentChunks().containsKey(new ChunkCoordIntPair(x, z));
	}
}
