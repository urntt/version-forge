package com.urntt.version.command.world;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.Dimensions;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.Tally;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Coordinates;
import com.urntt.version.feature.Features;
import java.util.ArrayList;
import java.util.Collection;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.util.BlockPos;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.WorldServer;

/** {@link Features#WORLD_COMMANDS}: {@code /forceload add|remove|query} for chunks that stay loaded. */
public final class ForceLoadCommand extends ReadCommand {
	private static final int OPERATOR = 2;
	private static final int MOST = 256;

	public ForceLoadCommand() {
		super(Features.WORLD_COMMANDS, "forceload", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		String action = reader.choice("add", "query", "remove");
		if (action.equals("query")) {
			Coordinates column = reader.hasNextPart() ? Coordinates.readColumn(reader) : null;
			reader.end();
			return column == null ? list(source) : query(source, chunk(column, source));
		}
		reader.nextPart();
		if (action.equals("remove") && reader.isNext("all")) {
			reader.end();
			WorldServer world = source.world();
			new ArrayList<>(ForcedChunks.of(world)).forEach(chunk -> ForcedChunks.remove(world, chunk));
			Replies.announce(source, "commands.version.forceload.removed.all", Dimensions.name(world));
			return 0;
		}
		reader.suggest("all");
		Coordinates from = Coordinates.readColumn(reader);
		Coordinates to = reader.hasNextPart() ? Coordinates.readColumn(reader) : from;
		reader.end();
		return change(source, chunk(from, source), chunk(to, source), action.equals("add"));
	}

	private static ChunkCoordIntPair chunk(final Coordinates column, final CommandSource source) {
		BlockPos pos = column.blockAt(source);
		return new ChunkCoordIntPair(pos.getX() >> 4, pos.getZ() >> 4);
	}

	private static String name(final ChunkCoordIntPair chunk) {
		return "[" + chunk.chunkXPos + ", " + chunk.chunkZPos + "]";
	}

	private static int query(final CommandSource source, final ChunkCoordIntPair chunk) throws CommandException {
		if (!ForcedChunks.of(source.world()).contains(chunk)) {
			throw Replies.failure(source, "commands.version.forceload.query.failure", name(chunk), Dimensions.name(source.world()));
		}
		Replies.tell(source, "commands.version.forceload.query.success", name(chunk), Dimensions.name(source.world()));
		return 1;
	}

	private static int list(final CommandSource source) throws CommandException {
		Collection<ChunkCoordIntPair> chunks = ForcedChunks.of(source.world());
		String names = chunks.stream().map(ForceLoadCommand::name).collect(Collectors.joining(", "));
		String dimension = Dimensions.name(source.world());
		if (chunks.isEmpty()) {
			throw Replies.failure(source, "commands.version.forceload.added.none", dimension);
		} else if (chunks.size() == 1) {
			Replies.tell(source, "commands.version.forceload.list.single", dimension, names);
		} else {
			Replies.tell(source, "commands.version.forceload.list.multiple", chunks.size(), dimension, names);
		}
		return chunks.size();
	}

	private static int change(final CommandSource source, final ChunkCoordIntPair from, final ChunkCoordIntPair to, final boolean isAdded)
			throws CommandException {
		ChunkCoordIntPair min = new ChunkCoordIntPair(Math.min(from.chunkXPos, to.chunkXPos), Math.min(from.chunkZPos, to.chunkZPos));
		ChunkCoordIntPair max = new ChunkCoordIntPair(Math.max(from.chunkXPos, to.chunkXPos), Math.max(from.chunkZPos, to.chunkZPos));
		long count = (max.chunkXPos - min.chunkXPos + 1L) * (max.chunkZPos - min.chunkZPos + 1L);
		if (count > MOST) {
			throw Replies.failure(source, "commands.version.forceload.toobig", MOST, count);
		}
		WorldServer world = source.world();
		Tally tally = new Tally();
		for (int x = min.chunkXPos; x <= max.chunkXPos; x++) {
			for (int z = min.chunkZPos; z <= max.chunkZPos; z++) {
				ChunkCoordIntPair chunk = new ChunkCoordIntPair(x, z);
				tally.add(name(chunk), isAdded ? ForcedChunks.add(world, chunk) : ForcedChunks.remove(world, chunk));
			}
		}
		if (tally.isEmpty()) {
			throw Replies.failure(source, isAdded ? "commands.version.forceload.added.failure" : "commands.version.forceload.removed.failure");
		}
		String dimension = Dimensions.name(world);
		if (tally.isOne()) {
			Replies.announce(source, isAdded ? "commands.version.forceload.added.single" : "commands.version.forceload.removed.single",
					tally.subject(), dimension);
		} else {
			Replies.announce(source, isAdded ? "commands.version.forceload.added.multiple" : "commands.version.forceload.removed.multiple",
					tally.subject(), dimension, name(min), name(max));
		}
		return tally.total();
	}
}
