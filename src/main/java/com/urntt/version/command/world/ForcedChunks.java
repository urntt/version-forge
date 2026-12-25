package com.urntt.version.command.world;

import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.google.common.collect.MapMaker;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeChunkManager;

/**
 * The chunks of {@code /forceload}, which stay loaded without anyone near them. Forge keeps chunks for mods and saves which;
 * each of its tickets holds only a few, so there can be many tickets.
 */
public final class ForcedChunks {
	private static final String CHUNKS = "Chunks";
	private static final Map<World, List<ForgeChunkManager.Ticket>> TICKETS = new MapMaker().weakKeys().makeMap();

	private ForcedChunks() {
	}

	/** Called once, before any world loads. */
	public static void register(final Object mod) {
		ForgeChunkManager.setForcedChunkLoadingCallback(mod, (tickets, world) -> TICKETS.put(world, new ArrayList<>(tickets)));
	}

	private static List<ForgeChunkManager.Ticket> tickets(final World world) {
		return TICKETS.computeIfAbsent(world, unused -> new ArrayList<>());
	}

	/** All of them, by their coordinates. */
	static Collection<ChunkCoordIntPair> of(final World world) {
		Set<ChunkCoordIntPair> chunks = new TreeSet<>(
				Comparator.<ChunkCoordIntPair>comparingInt(chunk -> chunk.chunkXPos).thenComparingInt(chunk -> chunk.chunkZPos));
		tickets(world).forEach(ticket -> chunks.addAll(saved(ticket)));
		return chunks;
	}

	/** Those that a ticket is for, which it also knows while the feature is off. */
	private static List<ChunkCoordIntPair> saved(final ForgeChunkManager.Ticket ticket) {
		int[] numbers = ticket.getModData().getIntArray(CHUNKS);
		List<ChunkCoordIntPair> chunks = new ArrayList<>();
		for (int index = 0; index + 1 < numbers.length; index += 2) {
			chunks.add(new ChunkCoordIntPair(numbers[index], numbers[index + 1]));
		}
		return chunks;
	}

	private static void save(final ForgeChunkManager.Ticket ticket, final List<ChunkCoordIntPair> chunks) {
		int[] numbers = new int[chunks.size() * 2];
		for (int index = 0; index < chunks.size(); index++) {
			numbers[index * 2] = chunks.get(index).chunkXPos;
			numbers[index * 2 + 1] = chunks.get(index).chunkZPos;
		}
		ticket.getModData().setTag(CHUNKS, new NBTTagIntArray(numbers));
	}

	/** Answers with whether that is new, and possible at all: Forge's settings limit how many chunks a mod can hold. */
	static boolean add(final WorldServer world, final ChunkCoordIntPair chunk) {
		if (of(world).contains(chunk)) {
			return false;
		}
		ForgeChunkManager.Ticket ticket = tickets(world).stream().filter(one -> saved(one).size() < one.getMaxChunkListDepth()).findFirst()
				.orElseGet(() -> request(world));
		if (ticket == null) {
			return false;
		}
		List<ChunkCoordIntPair> chunks = saved(ticket);
		chunks.add(chunk);
		save(ticket, chunks);
		force(world, ticket, chunk);
		return true;
	}

	private static ForgeChunkManager.Ticket request(final World world) {
		ForgeChunkManager.Ticket ticket = ForgeChunkManager.requestTicket(VersionMod.instance, world, ForgeChunkManager.Type.NORMAL);
		if (ticket != null) {
			tickets(world).add(ticket);
		}
		return ticket;
	}

	private static void force(final WorldServer world, final ForgeChunkManager.Ticket ticket, final ChunkCoordIntPair chunk) {
		ForgeChunkManager.forceChunk(ticket, chunk);
		world.theChunkProviderServer.loadChunk(chunk.chunkXPos, chunk.chunkZPos);
	}

	private static void release(final WorldServer world, final ForgeChunkManager.Ticket ticket, final ChunkCoordIntPair chunk) {
		ForgeChunkManager.unforceChunk(ticket, chunk);
		if (!world.getPlayerManager().hasPlayerInstance(chunk.chunkXPos, chunk.chunkZPos)) {
			// Vanilla only unloads chunks that a player leaves.
			world.theChunkProviderServer.dropChunk(chunk.chunkXPos, chunk.chunkZPos);
		}
	}

	static boolean remove(final WorldServer world, final ChunkCoordIntPair chunk) {
		for (ForgeChunkManager.Ticket ticket : tickets(world)) {
			List<ChunkCoordIntPair> chunks = saved(ticket);
			if (chunks.remove(chunk)) {
				release(world, ticket, chunk);
				save(ticket, chunks);
				if (chunks.isEmpty()) {
					ForgeChunkManager.releaseTicket(ticket);
					tickets(world).remove(ticket);
				}
				return true;
			}
		}
		return false;
	}

	/** Holds the chunks as long as the feature is on. */
	public static void tick(final WorldServer world) {
		List<ForgeChunkManager.Ticket> tickets = TICKETS.getOrDefault(world, Collections.emptyList());
		if (tickets.isEmpty()) {
			return;
		}
		boolean isOn = VersionRules.server(Features.WORLD_COMMANDS) == GameVersion.V26_4_1;
		for (ForgeChunkManager.Ticket ticket : tickets) {
			if (ticket.getChunkList().isEmpty() == isOn) {
				saved(ticket).forEach(chunk -> {
					if (isOn) {
						force(world, ticket, chunk);
					} else {
						release(world, ticket, chunk);
					}
				});
			}
		}
	}
}
