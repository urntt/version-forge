package com.urntt.version.command.form;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.BlockText;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Coordinates;
import com.urntt.version.feature.Features;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandResultStats;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/**
 * {@link Features#COMMAND_FORMS}: {@code /setblock}, {@code /fill}, and {@code /testforblock} with blocks like
 * {@code wool[color=red]} instead of a number after their name.
 */
final class BlockForms {
	private static final int MOST_BLOCKS = 32768;
	private static final String DESTROY = "destroy";
	private static final String HOLLOW = "hollow";
	private static final String KEEP = "keep";
	private static final String OUTLINE = "outline";
	private static final String REPLACE = "replace";
	private static final String STRICT = "strict";

	private BlockForms() {
	}

	/** Whether the block is one of these, or something else than a number follows it. */
	static boolean isNewer(final String[] args, final int block) {
		return args.length > block && BlockText.isNewer(args[block])
				|| args.length > block + 1 && !args[block + 1].isEmpty() && !args[block + 1].matches("-?\\d+");
	}

	static int test(final CommandSource source, final CommandReader reader) throws CommandException {
		Coordinates place = Coordinates.read(reader);
		reader.nextPart();
		BlockText block = BlockText.read(reader);
		reader.end();
		BlockPos pos = place.loadedAt(source);
		if (!block.isAt(source.getEntityWorld(), pos)) {
			throw Replies.failure(source, "commands.version.testforblock.failed", pos.getX(), pos.getY(), pos.getZ());
		}
		Replies.announce(source, "commands.version.testforblock.success", pos.getX(), pos.getY(), pos.getZ());
		return 1;
	}

	static int set(final CommandSource source, final CommandReader reader) throws CommandException {
		Coordinates place = Coordinates.read(reader);
		reader.nextPart();
		BlockText block = BlockText.read(reader);
		String mode = reader.hasNextPart() ? reader.choice(DESTROY, KEEP, REPLACE, STRICT) : REPLACE;
		reader.end();
		World world = source.getEntityWorld();
		BlockPos pos = place.loadedAt(source);
		if (mode.equals(KEEP) && !world.isAirBlock(pos)) {
			throw Replies.failure(source, "commands.version.setblock.failed");
		}
		if (mode.equals(DESTROY)) {
			world.destroyBlock(pos, true);
		}
		Block old = world.getBlockState(pos).getBlock();
		// Nothing is left to do if there should only be air.
		boolean isDone = mode.equals(DESTROY) && block.block() == Blocks.air && old == Blocks.air;
		if (!isDone && !block.place(world, pos)) {
			throw Replies.failure(source, "commands.version.setblock.failed");
		}
		if (!mode.equals(STRICT)) {
			world.notifyNeighborsRespectDebug(pos, old);
		}
		source.setCommandStat(CommandResultStats.Type.AFFECTED_BLOCKS, 1);
		Replies.announce(source, "commands.version.setblock.success", pos.getX(), pos.getY(), pos.getZ());
		return 1;
	}

	static int fill(final CommandSource source, final CommandReader reader) throws CommandException {
		Coordinates start = Coordinates.read(reader);
		reader.nextPart();
		Coordinates end = Coordinates.read(reader);
		reader.nextPart();
		BlockText block = BlockText.read(reader);
		String mode = reader.hasNextPart() ? reader.choice(DESTROY, HOLLOW, KEEP, OUTLINE, REPLACE, STRICT) : REPLACE;
		BlockText replaced = null;
		if (mode.equals(REPLACE) && reader.hasNextPart()) {
			replaced = BlockText.read(reader);
			// What to do can also come after what to replace.
			mode = reader.hasNextPart() ? reader.choice(DESTROY, HOLLOW, OUTLINE, STRICT) : REPLACE;
		}
		reader.end();
		BlockPos from = start.loadedAt(source);
		BlockPos to = end.loadedAt(source);
		BlockPos min = new BlockPos(Math.min(from.getX(), to.getX()), Math.min(from.getY(), to.getY()), Math.min(from.getZ(), to.getZ()));
		BlockPos max = new BlockPos(Math.max(from.getX(), to.getX()), Math.max(from.getY(), to.getY()), Math.max(from.getZ(), to.getZ()));
		long volume = (max.getX() - min.getX() + 1L) * (max.getY() - min.getY() + 1L) * (max.getZ() - min.getZ() + 1L);
		if (volume > MOST_BLOCKS) {
			throw Replies.failure(source, "commands.version.fill.toobig", MOST_BLOCKS, volume);
		}
		if (!source.getEntityWorld().isAreaLoaded(min, max)) {
			throw Replies.failure(source, "commands.version.not_loaded");
		}
		int count = new Filling(source.getEntityWorld(), min, max, block, mode, replaced).run();
		if (count == 0) {
			throw Replies.failure(source, "commands.version.fill.failed");
		}
		source.setCommandStat(CommandResultStats.Type.AFFECTED_BLOCKS, count);
		Replies.announce(source, "commands.version.fill.success", count);
		return count;
	}

	/** One {@code /fill}. */
	private static final class Filling {
		private static final int UPDATE_CLIENTS = 2;

		private final World world;
		private final BlockPos min;
		private final BlockPos max;
		private final BlockText block;
		private final String mode;
		private final BlockText replaced;

		private Filling(final World world, final BlockPos min, final BlockPos max, final BlockText block, final String mode,
				final BlockText replaced) {
			this.world = world;
			this.min = min;
			this.max = max;
			this.block = block;
			this.mode = mode;
			this.replaced = replaced;
		}

		private int run() {
			List<BlockPos> changed = new ArrayList<>();
			List<Block> old = new ArrayList<>();
			int count = 0;
			for (BlockPos pos : BlockPos.getAllInBox(this.min, this.max)) {
				if (this.replaced != null && !this.replaced.isAt(this.world, pos) || this.mode.equals(KEEP) && !this.world.isAirBlock(pos)) {
					continue;
				}
				IBlockState before = this.world.getBlockState(pos);
				boolean isDestroyed = this.mode.equals(DESTROY) && this.world.destroyBlock(pos, true);
				if (this.place(pos)) {
					changed.add(pos);
					old.add(before.getBlock());
					count++;
				} else if (isDestroyed) {
					count++;
				}
			}
			if (!this.mode.equals(STRICT)) {
				for (int index = 0; index < changed.size(); index++) {
					this.world.notifyNeighborsRespectDebug(changed.get(index), old.get(index));
				}
			}
			return count;
		}

		private boolean place(final BlockPos pos) {
			boolean isInside = pos.getX() > this.min.getX() && pos.getX() < this.max.getX() && pos.getY() > this.min.getY()
					&& pos.getY() < this.max.getY() && pos.getZ() > this.min.getZ() && pos.getZ() < this.max.getZ();
			if (isInside && this.mode.equals(OUTLINE)) {
				return false;
			}
			return isInside && this.mode.equals(HOLLOW) ? this.world.setBlockState(pos, Blocks.air.getDefaultState(), UPDATE_CLIENTS)
					: this.block.place(this.world, pos);
		}
	}
}
