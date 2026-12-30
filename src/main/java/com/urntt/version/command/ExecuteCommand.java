package com.urntt.version.command;

import com.urntt.version.VersionRules;
import com.urntt.version.command.data.DataHolder;
import com.urntt.version.command.function.Functions;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Coordinates;
import com.urntt.version.command.parse.DataPath;
import com.urntt.version.command.parse.ScoreHolders;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.command.show.BossBar;
import com.urntt.version.command.show.BossBars;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagLong;
import net.minecraft.nbt.NBTTagShort;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * {@link Features#EXECUTE_COMMAND}: {@code /execute} with subcommands that change as whom, where, and whether a command runs,
 * one after another. 1.8.9's own form goes on to work, because it starts with an entity.
 */
public final class ExecuteCommand {
	private static final String RUN = "run";
	private static final String IF = "if";
	private static final String[] WORDS = {"align", "anchored", "as", "at", "facing", IF, "in", "on", "positioned", "rotated", RUN, "store",
			"summon", "unless"};
	private static final String[] NUMBERS = {"byte", "double", "float", "int", "long", "short"};
	/** How many runs one command can become, as the game rule {@code max_command_forks} of 26.4.1 has it. */
	private static final int MOST_RUNS = 65536;

	private ExecuteCommand() {
	}

	/** The words that such a command starts with. 1.8.9's {@code /execute <entity> <x> <y> <z> <command>} has none of them. */
	public static String[] words() {
		return WORDS.clone();
	}

	/** Runs the whole command, and tells whoever counts how many runs were a success. */
	public static int runCounted(final CommandSource origin, final CommandReader reader) throws CommandException {
		int count = run(origin, reader);
		if (!reader.isSuggesting()) {
			CommandResult.setSuccesses(count);
		}
		return count;
	}

	private static ExecuteStep single(final Change change) {
		return new ExecuteStep() {
			@Override
			public void apply(final CommandSource source, final List<CommandSource> next) throws CommandException {
				next.add(change.apply(source));
			}

			@Override
			public boolean isFork() {
				return false;
			}
		};
	}

	@FunctionalInterface
	private interface Change {
		CommandSource apply(CommandSource source) throws CommandException;
	}

	/** One source for each of some entities. */
	private static ExecuteStep forEach(final Selector selector, final BiFunction<CommandSource, Entity, CommandSource> change) {
		return (source, next) -> selector.find(source).forEach(entity -> next.add(change.apply(source, entity)));
	}

	/** Answers with how many runs were a success. */
	public static int run(final CommandSource origin, final CommandReader reader) throws CommandException {
		List<ExecuteStep> steps = new ArrayList<>();
		String command = null;
		while (command == null) {
			String word = reader.choice(WORDS);
			if (!word.equals(RUN)) {
				steps.add(read(word, reader));
				if (!reader.hasNextPart()) {
					break;
				}
				continue;
			}
			reader.nextPart();
			if (isExecute(reader)) {
				// What follows goes on with the same sources.
				reader.part();
				reader.nextPart();
				continue;
			}
			reader.suggestCommand(origin);
			command = reader.rest();
			if (reader.isSuggesting()) {
				return 0;
			}
		}
		if (reader.isSuggesting()) {
			reader.end();
		}
		if (command == null && !(steps.get(steps.size() - 1) instanceof Conditions.Condition)) {
			throw reader.error("commands.version.parse.incomplete");
		}
		return runAll(origin, steps, command);
	}

	/** @param command null if the last step is a condition, which itself is the command then */
	private static int runAll(final CommandSource origin, final List<ExecuteStep> steps, final String command) throws CommandException {
		List<CommandSource> sources = Collections.singletonList(origin);
		boolean isForked = false;
		for (ExecuteStep step : command == null ? steps.subList(0, steps.size() - 1) : steps) {
			isForked |= step.isFork();
			List<CommandSource> next = new ArrayList<>();
			for (CommandSource source : sources) {
				try {
					step.apply(source, next);
				} catch (CommandException e) {
					if (!isForked) {
						throw e;
					}
				}
			}
			if (next.size() >= MOST_RUNS) {
				throw Replies.failure(origin, "commands.version.too_many_runs", MOST_RUNS);
			}
			sources = next;
		}
		int count = 0;
		for (CommandSource source : sources) {
			CommandSource last = isForked ? source.asOneOfMany() : source.afresh();
			count += command == null ? test(last, (Conditions.Condition) steps.get(steps.size() - 1), isForked) : run(last, command);
			if (Functions.isOver()) {
				break;
			}
		}
		return count;
	}

	private static int run(final CommandSource source, final String command) {
		boolean isSuccess = MinecraftServer.getServer().getCommandManager().executeCommand(source, command) > 0;
		if (!source.result().isNone()) {
			source.finish(isSuccess, isSuccess ? source.result().value() : 0);
		}
		return isSuccess ? 1 : 0;
	}

	private static int test(final CommandSource source, final Conditions.Condition condition, final boolean isOneOfMany) throws CommandException {
		int value;
		try {
			value = condition.answer(source);
		} catch (CommandException e) {
			source.finish(false, 0);
			if (isOneOfMany) {
				return 0;
			}
			throw e;
		}
		source.setCommandStat(CommandResultStats.Type.QUERY_RESULT, value);
		source.finish(true, value);
		return 1;
	}

	private static boolean isExecute(final CommandReader reader) {
		int start = reader.place();
		String name = reader.part();
		reader.skipSpaces();
		boolean isNewer = (name.equals("execute") || name.equals("/execute")) && Arrays.asList(WORDS).contains(reader.peekPart());
		reader.goTo(start);
		return isNewer;
	}

	private static ExecuteStep read(final String word, final CommandReader reader) throws CommandException {
		reader.nextPart();
		switch (word) {
		case "as":
			return forEach(Selector.read(reader), CommandSource::withEntity);
		case "at":
			return forEach(Selector.read(reader), (source, entity) -> source.withWorld(entity.worldObj).withPosition(entity.getPositionVector())
					.withRotation(entity.rotationYaw, entity.rotationPitch));
		case "align":
			String axes = readAxes(reader);
			return single(source -> source.withPosition(align(source.getPositionVector(), axes)));
		case "anchored":
			boolean isAtEyes = readAnchor(reader);
			return single(source -> source.withAnchor(isAtEyes));
		case "facing":
			return readFacing(reader);
		case "in":
			World world = Dimensions.read(reader);
			return single(source -> source.withPosition(Dimensions.scale(source.getPositionVector(), source.getEntityWorld(), world)).withWorld(world));
		case "on":
			String relation = reader.choice(Relations.names());
			return (source, next) -> {
				if (source.getCommandSenderEntity() != null) {
					Relations.find(source.getCommandSenderEntity(), relation).forEach(entity -> next.add(source.withEntity(entity)));
				}
			};
		case "positioned":
			return readPositioned(reader);
		case "rotated":
			if (reader.isNext("as")) {
				reader.nextPart();
				return forEach(Selector.read(reader), (source, entity) -> source.withRotation(entity.rotationYaw, entity.rotationPitch));
			}
			reader.suggest("as", "~");
			Coordinates.Rotation rotation = Coordinates.Rotation.read(reader);
			return single(source -> source.withRotation(rotation.yaw(source), rotation.pitch(source)));
		case "store":
			return readStore(reader);
		case "summon":
			Summoning summoning = Summoning.read(reader);
			return single(source -> source.withEntity(summoning.summon(source)));
		default:
			return Conditions.read(reader, word.equals(IF));
		}
	}

	private static boolean readAnchor(final CommandReader reader) throws CommandException {
		return reader.choice("eyes", "feet").equals("eyes");
	}

	private static ExecuteStep readFacing(final CommandReader reader) throws CommandException {
		if (reader.isNext("entity")) {
			reader.nextPart();
			Selector selector = Selector.read(reader);
			reader.nextPart();
			boolean isAtEyes = readAnchor(reader);
			return forEach(selector, (source, entity) -> source.facing(
					entity.getPositionVector().addVector(0.0, isAtEyes ? entity.getEyeHeight() : 0.0, 0.0)));
		}
		reader.suggest("entity", "~", "^");
		Coordinates target = Coordinates.read(reader);
		return single(source -> source.facing(target.at(source)));
	}

	private static ExecuteStep readPositioned(final CommandReader reader) throws CommandException {
		if (reader.isNext("as")) {
			reader.nextPart();
			return forEach(Selector.read(reader), (source, entity) -> source.withPosition(entity.getPositionVector()));
		}
		if (reader.isNext("over")) {
			reader.nextPart();
			String surface = reader.choice(Surfaces.names());
			return single(source -> {
				Vec3 position = source.getPositionVector();
				BlockPos pos = new BlockPos(position);
				if (!source.getEntityWorld().isBlockLoaded(new BlockPos(pos.getX(), 0, pos.getZ()))) {
					throw Replies.failure(source, "commands.version.not_loaded");
				}
				return source.withPosition(new Vec3(position.xCoord, Surfaces.height(source.getEntityWorld(), pos, surface), position.zCoord));
			});
		}
		reader.suggest("as", "over", "~", "^");
		Coordinates target = Coordinates.read(reader);
		return single(source -> source.withPosition(target.at(source)).withAnchor(false));
	}

	private static String readAxes(final CommandReader reader) throws CommandException {
		int start = reader.place();
		reader.suggest("x", "y", "z", "xy", "xz", "yz", "xyz");
		String axes = reader.word();
		if (!axes.matches("(?!.*(.).*\\1)[xyz]{1,3}")) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.axes");
		}
		return axes;
	}

	private static Vec3 align(final Vec3 position, final String axes) {
		return new Vec3(axes.contains("x") ? Math.floor(position.xCoord) : position.xCoord,
				axes.contains("y") ? Math.floor(position.yCoord) : position.yCoord,
				axes.contains("z") ? Math.floor(position.zCoord) : position.zCoord);
	}

	// Storing what comes of the command

	private static ExecuteStep readStore(final CommandReader reader) throws CommandException {
		boolean isResult = reader.choice("result", "success").equals("result");
		reader.nextPart();
		if (reader.isNext("score")) {
			reader.nextPart();
			ScoreHolders.Reference holders = ScoreHolders.readAll(reader);
			reader.nextPart();
			ScoreObjective objective = ScoreHolders.readObjective(reader);
			return single(source -> {
				Collection<String> names = holders.in(source);
				return source.withListener((isSuccess, value) -> {
					Scoreboard scoreboard = ScoreHolders.scoreboard();
					names.forEach(name -> scoreboard.getValueFromObjective(name, objective).setScorePoints(number(isResult, isSuccess, value)));
				});
			});
		}
		if (reader.isNext("bossbar")) {
			reader.nextPart();
			ResourceLocation id = new ResourceLocation(reader.name(() -> BossBars.get().names()));
			reader.nextPart();
			boolean isValue = reader.choice("value", "max").equals("value");
			return single(source -> {
				BossBar bar = BossBars.get().need(source, id);
				return source.withListener((isSuccess, value) -> {
					int number = number(isResult, isSuccess, value);
					if (isValue) {
						bar.setValue(number);
					} else {
						bar.setMax(number);
					}
				});
			});
		}
		reader.suggest("block", "bossbar", "entity", "score", "storage");
		return readStoreData(reader, isResult);
	}

	private static ExecuteStep readStoreData(final CommandReader reader, final boolean isResult) throws CommandException {
		DataHolder.Reference holder = DataHolder.read(reader);
		reader.nextPart();
		DataPath path = DataPath.read(reader);
		reader.nextPart();
		String type = reader.choice(NUMBERS);
		reader.nextPart();
		double scale = reader.decimal();
		return single(source -> {
			DataHolder data = holder.in(source);
			return source.withListener((isSuccess, value) -> {
				NBTTagCompound changed = data.get();
				try {
					path.set(source, changed, tag(type, number(isResult, isSuccess, value) * scale));
					data.set(source, changed);
				} catch (CommandException e) {
					// 26.4.1 leaves everything as it is, too, if there is no place for it.
				}
			});
		});
	}

	private static int number(final boolean isResult, final boolean isSuccess, final int value) {
		return isResult ? value : isSuccess ? 1 : 0;
	}

	private static NBTBase tag(final String type, final double number) {
		switch (type) {
		case "byte":
			return new NBTTagByte((byte) number);
		case "double":
			return new NBTTagDouble(number);
		case "float":
			return new NBTTagFloat((float) number);
		case "int":
			return new NBTTagInt((int) number);
		case "long":
			return new NBTTagLong((long) number);
		default:
			return new NBTTagShort((short) number);
		}
	}
}
