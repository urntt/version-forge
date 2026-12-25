package com.urntt.version.command.function;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.feature.Features;
import java.util.List;
import net.minecraft.command.CommandException;

/** {@link Features#FUNCTION_COMMANDS}: {@code /schedule function <name> <time> [append|replace]} and {@code /schedule clear <name>}. */
public final class ScheduleCommand extends ReadCommand {
	private static final int OPERATOR = 2;

	public ScheduleCommand() {
		super(Features.FUNCTION_COMMANDS, "schedule", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		boolean isNew = reader.choice("clear", "function").equals("function");
		reader.nextPart();
		if (!isNew) {
			reader.suggest(() -> ScheduledFunctions.get().names());
			String name = Functions.Called.parse(reader.part()).toString();
			reader.end();
			int count = ScheduledFunctions.get().remove(name);
			if (count == 0) {
				throw Replies.failure(source, "commands.version.schedule.cleared.failure", name);
			}
			Replies.announce(source, "commands.version.schedule.cleared.success", count, name);
			return count;
		}
		Functions.Called called = Functions.read(reader);
		reader.nextPart();
		int ticks = reader.time();
		boolean isReplacing = !reader.hasNextPart() || reader.choice("append", "replace").equals("replace");
		reader.end();
		return schedule(source, called, ticks, isReplacing);
	}

	private static int schedule(final CommandSource source, final Functions.Called called, final int ticks, final boolean isReplacing)
			throws CommandException {
		List<CommandFunction> functions = called.need(source);
		if (ticks == 0) {
			throw Replies.failure(source, "commands.version.schedule.same_tick");
		}
		if (!called.isGroup && functions.get(0).hasGaps()) {
			throw Replies.failure(source, "commands.version.schedule.macro");
		}
		long time = ScheduledFunctions.world().getTotalWorldTime() + ticks;
		if (isReplacing) {
			ScheduledFunctions.get().remove(called.toString());
		}
		ScheduledFunctions.get().add(called.toString(), time);
		Replies.announce(source, called.isGroup ? "commands.version.schedule.created.tag" : "commands.version.schedule.created.function",
				Functions.name(called.id), ticks, time);
		return (int) Math.floorMod(time, (long) Integer.MAX_VALUE);
	}
}
