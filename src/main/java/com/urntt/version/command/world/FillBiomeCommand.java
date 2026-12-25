package com.urntt.version.command.world;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Coordinates;
import com.urntt.version.data.BiomeNames;
import com.urntt.version.feature.Features;
import com.urntt.version.network.BiomesPayload;
import com.urntt.version.network.VersionNetworking;
import net.minecraft.command.CommandException;
import net.minecraft.util.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;

/**
 * {@link Features#WORLD_COMMANDS}: {@code /fillbiome <from> <to> <biome> [replace <biome>]}. A biome of 1.8.9 reaches from the
 * bottom of the world to its top, so the heights only count for how much there is to fill.
 */
public final class FillBiomeCommand extends ReadCommand {
	private static final int OPERATOR = 2;
	private static final int MOST_BLOCKS = 32768;
	private static final int CHUNK = 15;

	public FillBiomeCommand() {
		super(Features.WORLD_COMMANDS, "fillbiome", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		Coordinates start = Coordinates.read(reader);
		reader.nextPart();
		Coordinates end = Coordinates.read(reader);
		reader.nextPart();
		BiomeGenBase biome = BiomeNames.read(reader);
		BiomeGenBase replaced = null;
		if (reader.hasNextPart()) {
			reader.choice("replace");
			reader.nextPart();
			replaced = BiomeNames.read(reader);
		}
		reader.end();
		BlockPos from = start.loadedAt(source);
		BlockPos to = end.loadedAt(source);
		BlockPos min = new BlockPos(Math.min(from.getX(), to.getX()), Math.min(from.getY(), to.getY()), Math.min(from.getZ(), to.getZ()));
		BlockPos max = new BlockPos(Math.max(from.getX(), to.getX()), Math.max(from.getY(), to.getY()), Math.max(from.getZ(), to.getZ()));
		long volume = (max.getX() - min.getX() + 1L) * (max.getY() - min.getY() + 1L) * (max.getZ() - min.getZ() + 1L);
		if (volume > MOST_BLOCKS) {
			throw Replies.failure(source, "commands.version.fillbiome.toobig", MOST_BLOCKS, volume);
		}
		if (!source.getEntityWorld().isAreaLoaded(min, max)) {
			throw Replies.failure(source, "commands.version.not_loaded");
		}
		int count = 0;
		for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++) {
			for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) {
				count += fill(source.world(), source.getEntityWorld().getChunkFromChunkCoords(x, z), min, max, biome, replaced);
			}
		}
		if (count == 0) {
			throw Replies.failure(source, "commands.version.fillbiome.no_changes");
		}
		Replies.announce(source, "commands.version.fillbiome.success.count", count, min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(),
				max.getZ());
		return count;
	}

	private static int fill(final WorldServer world, final Chunk chunk, final BlockPos min, final BlockPos max, final BiomeGenBase biome,
			final BiomeGenBase replaced) {
		byte[] biomes = chunk.getBiomeArray();
		int count = 0;
		for (int x = Math.max(min.getX(), chunk.xPosition << 4); x <= Math.min(max.getX(), (chunk.xPosition << 4) + CHUNK); x++) {
			for (int z = Math.max(min.getZ(), chunk.zPosition << 4); z <= Math.min(max.getZ(), (chunk.zPosition << 4) + CHUNK); z++) {
				BiomeGenBase old = chunk.getBiome(new BlockPos(x, 0, z), world.getWorldChunkManager());
				if (old != biome && (replaced == null || old == replaced)) {
					biomes[(z & CHUNK) << 4 | x & CHUNK] = (byte) biome.biomeID;
					count++;
				}
			}
		}
		if (count > 0) {
			chunk.setChunkModified();
			VersionNetworking.sendBiomes(world, new BiomesPayload(chunk.xPosition, chunk.zPosition, biomes.clone()));
		}
		return count;
	}
}
