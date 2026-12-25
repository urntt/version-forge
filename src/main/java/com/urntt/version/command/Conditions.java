package com.urntt.version.command;

import com.urntt.version.command.data.DataHolder;
import com.urntt.version.command.data.ItemHolder;
import com.urntt.version.command.data.ItemSlots;
import com.urntt.version.command.data.ItemText;
import com.urntt.version.command.function.CommandFunction;
import com.urntt.version.command.function.Functions;
import com.urntt.version.command.parse.BlockText;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Coordinates;
import com.urntt.version.command.parse.DataPath;
import com.urntt.version.command.parse.ScoreHolders;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.command.show.Stopwatches;
import com.urntt.version.data.BiomeNames;
import com.urntt.version.data.Range;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandException;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;

/** What {@code /execute if} and {@code /execute unless} can ask. */
final class Conditions {
	private static final String[] WORDS = {"biome", "block", "blocks", "data", "dimension", "entity", "function", "items", "loaded", "score",
			"slots", "stopwatch"};
	private static final int MOST_BLOCKS = 32768;
	private static final int NOT_MET = -1;

	private Conditions() {
	}

	/** Something that is so or not. Some also count, such as how many entities there are. */
	@FunctionalInterface
	private interface Test {
		/** How many there are, or 1 for what cannot be counted; below 0 if it is not so. */
		int count(CommandSource source) throws CommandException;
	}

	/** Reads what comes after {@code if} or {@code unless}. */
	static ExecuteStep read(final CommandReader reader, final boolean isExpected) throws CommandException {
		String word = reader.choice(WORDS);
		reader.nextPart();
		switch (word) {
		case "function":
			Functions.Called called = Functions.read(reader);
			return (source, next) -> {
				if ((returned(source, called) != 0) == isExpected) {
					next.add(source);
				}
			};
		case "blocks":
			return new Condition(readBlocks(reader), isExpected, true);
		case "data":
			DataHolder.Reference holder = DataHolder.read(reader);
			reader.nextPart();
			DataPath path = DataPath.read(reader);
			return new Condition(source -> met(path.find(holder.in(source).get()).size()), isExpected, true);
		case "entity":
			Selector selector = Selector.read(reader);
			return new Condition(source -> met(selector.find(source).size()), isExpected, true);
		case "items":
		case "slots":
			return new Condition(readItems(reader, word.equals("items")), isExpected, true);
		default:
			Plain test = readPlain(word, reader);
			return new Condition(source -> test.test(source) ? 1 : NOT_MET, isExpected, false);
		}
	}

	private static int met(final int count) {
		return count == 0 ? NOT_MET : count;
	}

	@FunctionalInterface
	private interface Plain {
		boolean test(CommandSource source) throws CommandException;
	}

	/** What the first of the functions that has a {@code /return} gives back, or else 0. */
	private static int returned(final CommandSource source, final Functions.Called called) throws CommandException {
		for (CommandFunction function : called.need(source)) {
			Functions.Returned returned = Functions.run(source, function, null);
			if (returned != null) {
				return returned.value;
			}
		}
		return 0;
	}

	private static Plain readPlain(final String word, final CommandReader reader) throws CommandException {
		switch (word) {
		case "biome":
			Coordinates place = Coordinates.read(reader);
			reader.nextPart();
			BiomeGenBase biome = BiomeNames.read(reader);
			return source -> source.getEntityWorld().getBiomeGenForCoords(place.loadedAt(source)) == biome;
		case "block":
			Coordinates pos = Coordinates.read(reader);
			reader.nextPart();
			BlockText block = BlockText.read(reader);
			return source -> block.isAt(source.getEntityWorld(), pos.loadedAt(source));
		case "dimension":
			WorldServer world = Dimensions.read(reader);
			return source -> source.getEntityWorld() == world;
		case "loaded":
			Coordinates chunk = Coordinates.read(reader);
			return source -> {
				BlockPos found = chunk.blockAt(source);
				return source.getEntityWorld().isBlockLoaded(new BlockPos(found.getX(), 0, found.getZ()));
			};
		case "score":
			return readScore(reader);
		default:
			ResourceLocation id = new ResourceLocation(reader.name(() -> Stopwatches.get().names()));
			reader.nextPart();
			Range range = Range.read(reader, false, false);
			return source -> range.contains(Stopwatches.get().seconds(source, id));
		}
	}

	private static Plain readScore(final CommandReader reader) throws CommandException {
		ScoreHolders.Reference holder = ScoreHolders.readOne(reader);
		reader.nextPart();
		ScoreObjective objective = ScoreHolders.readObjective(reader);
		reader.nextPart();
		String operator = reader.choice("<", "<=", "=", ">", ">=", "matches");
		reader.nextPart();
		if (operator.equals("matches")) {
			Range range = Range.read(reader, true, false);
			return source -> {
				Integer score = score(holder.one(source), objective);
				return score != null && range.contains(score);
			};
		}
		ScoreHolders.Reference otherHolder = ScoreHolders.readOne(reader);
		reader.nextPart();
		ScoreObjective otherObjective = ScoreHolders.readObjective(reader);
		return source -> {
			Integer score = score(holder.one(source), objective);
			Integer other = score(otherHolder.one(source), otherObjective);
			return score != null && other != null && compare(operator, score, other);
		};
	}

	private static Integer score(final String holder, final ScoreObjective objective) {
		Scoreboard scoreboard = ScoreHolders.scoreboard();
		return scoreboard.entityHasObjective(holder, objective) ? scoreboard.getValueFromObjective(holder, objective).getScorePoints() : null;
	}

	static boolean compare(final String operator, final int score, final int other) {
		switch (operator) {
		case "<":
			return score < other;
		case "<=":
			return score <= other;
		case ">":
			return score > other;
		case ">=":
			return score >= other;
		default:
			return score == other;
		}
	}

	private static Test readItems(final CommandReader reader, final boolean countsItems) throws CommandException {
		ItemHolder.Reference holder = ItemHolder.read(reader);
		reader.nextPart();
		ItemSlots.Named slots = ItemSlots.read(reader);
		Predicate<ItemStack> test;
		if (countsItems) {
			reader.nextPart();
			test = ItemText.readTest(reader);
		} else {
			test = null;
		}
		return source -> {
			List<ItemHolder> holders = holder.in(source, "commands.version.item.source.not_a_container");
			return met(countsItems ? ItemHolder.all(holders, slots.slots).stream().filter(test).mapToInt(stack -> stack.stackSize).sum()
					: ItemHolder.count(holders, slots.slots));
		};
	}

	private static Test readBlocks(final CommandReader reader) throws CommandException {
		Coordinates start = Coordinates.read(reader);
		reader.nextPart();
		Coordinates end = Coordinates.read(reader);
		reader.nextPart();
		Coordinates destination = Coordinates.read(reader);
		reader.nextPart();
		boolean isMasked = reader.choice("all", "masked").equals("masked");
		return source -> countEqual(source, start.loadedAt(source), end.loadedAt(source), destination.loadedAt(source), isMasked);
	}

	/** How many blocks two areas have in common if all are equal, except air if it does not count. */
	private static int countEqual(final CommandSource source, final BlockPos start, final BlockPos end, final BlockPos destination,
			final boolean isMasked) throws CommandException {
		BlockPos min = new BlockPos(Math.min(start.getX(), end.getX()), Math.min(start.getY(), end.getY()), Math.min(start.getZ(), end.getZ()));
		BlockPos max = new BlockPos(Math.max(start.getX(), end.getX()), Math.max(start.getY(), end.getY()), Math.max(start.getZ(), end.getZ()));
		long size = (max.getX() - min.getX() + 1L) * (max.getY() - min.getY() + 1L) * (max.getZ() - min.getZ() + 1L);
		if (size > MOST_BLOCKS) {
			throw Replies.failure(source, "commands.version.too_many_blocks", MOST_BLOCKS, size);
		}
		World world = source.getEntityWorld();
		int count = 0;
		for (BlockPos pos : BlockPos.getAllInBox(min, max)) {
			IBlockState state = world.getBlockState(pos);
			if (isMasked && state.getBlock().getMaterial() == Material.air) {
				continue;
			}
			BlockPos other = pos.add(destination.subtract(min));
			if (state != world.getBlockState(other) || !hasEqualData(world, pos, other)) {
				return NOT_MET;
			}
			count++;
		}
		return count;
	}

	private static boolean hasEqualData(final World world, final BlockPos pos, final BlockPos other) {
		TileEntity entity = world.getTileEntity(pos);
		if (entity == null) {
			return true;
		}
		TileEntity otherEntity = world.getTileEntity(other);
		if (otherEntity == null) {
			return false;
		}
		NBTTagCompound data = BlockText.dataOf(entity);
		NBTTagCompound otherData = BlockText.dataOf(otherEntity);
		for (String axis : new String[] {"x", "y", "z"}) {
			data.removeTag(axis);
			otherData.removeTag(axis);
		}
		return data.equals(otherData);
	}

	/** A condition, which can also be the whole command and then tells how it is. */
	static final class Condition implements ExecuteStep {
		private final Test test;
		private final boolean isExpected;
		private final boolean isCounted;

		private Condition(final Test test, final boolean isExpected, final boolean isCounted) {
			this.test = test;
			this.isExpected = isExpected;
			this.isCounted = isCounted;
		}

		@Override
		public void apply(final CommandSource source, final List<CommandSource> next) throws CommandException {
			if (this.test.count(source) >= 0 == this.isExpected) {
				next.add(source);
			}
		}

		/**
		 * Tells whoever gave the command how it is.
		 *
		 * @return the number of the command
		 * @throws CommandException if it is not as expected
		 */
		int answer(final CommandSource source) throws CommandException {
			int count = this.test.count(source);
			if (count >= 0 == this.isExpected) {
				if (this.isCounted && this.isExpected) {
					Replies.tell(source, "commands.version.execute.pass_count", count);
					return count;
				}
				Replies.tell(source, "commands.version.execute.pass");
				return 1;
			}
			throw this.isCounted && count >= 0 ? Replies.failure(source, "commands.version.execute.fail_count", count)
					: Replies.failure(source, "commands.version.execute.fail");
		}
	}
}
