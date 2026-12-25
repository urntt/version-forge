package com.urntt.version.command.parse;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.Replies;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;

/** Those who have scores: players by their names, other entities by their ids, and any other name. */
public final class ScoreHolders {
	private static final String EVERYONE = "*";

	private ScoreHolders() {
	}

	public static Scoreboard scoreboard() {
		return MinecraftServer.getServer().worldServerForDimension(0).getScoreboard();
	}

	public static String name(final Entity entity) {
		return entity instanceof EntityPlayerMP ? entity.getName() : entity.getUniqueID().toString();
	}

	/** Those who are meant, wherever the command runs. */
	@FunctionalInterface
	public interface Reference {
		/** At least one name. */
		Collection<String> in(CommandSource source) throws CommandException;

		default String one(final CommandSource source) throws CommandException {
			return this.in(source).iterator().next();
		}
	}

	/** Reads those who are meant: a selector, a name that nobody needs to have, or {@code *} for all with a score. */
	public static Reference readAll(final CommandReader reader) throws CommandException {
		return read(reader, false);
	}

	/** Reads who is meant, which can only be one. */
	public static Reference readOne(final CommandReader reader) throws CommandException {
		return read(reader, true);
	}

	private static Reference read(final CommandReader reader, final boolean isOne) throws CommandException {
		if (reader.peek() == '@') {
			Selector selector = isOne ? Selector.readOne(reader) : Selector.read(reader);
			return source -> selector.need(source).stream().map(ScoreHolders::name).collect(Collectors.toList());
		}
		Selector.suggest(reader);
		if (!isOne && reader.isNext(EVERYONE)) {
			return source -> {
				List<String> all = new ArrayList<>(scoreboard().getObjectiveNames());
				if (all.isEmpty()) {
					throw Replies.failure(source, "commands.version.no_holder");
				}
				return all;
			};
		}
		String name = reader.part();
		if (name.isEmpty()) {
			throw reader.error("commands.version.parse.incomplete");
		}
		return source -> {
			List<Entity> found = name.indexOf('-') > 0 ? Selector.read(new CommandReader(source, name)).find(source) : Collections.emptyList();
			return Collections.singletonList(found.isEmpty() ? name : name(found.get(0)));
		};
	}

	public static ScoreObjective readObjective(final CommandReader reader) throws CommandException {
		int start = reader.place();
		reader.suggest(() -> scoreboard().getScoreObjectives().stream().map(ScoreObjective::getName).collect(Collectors.toList()));
		String name = reader.part();
		ScoreObjective objective = scoreboard().getObjective(name);
		if (objective == null) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.objective", name);
		}
		return objective;
	}

	/** The same for an objective whose scores commands can change. */
	public static ScoreObjective readWritableObjective(final CommandReader reader) throws CommandException {
		ScoreObjective objective = readObjective(reader);
		if (objective.getCriteria().isReadOnly()) {
			throw reader.error("commands.version.parse.read_only", objective.getName());
		}
		return objective;
	}
}
