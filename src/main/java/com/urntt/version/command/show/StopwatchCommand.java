package com.urntt.version.command.show;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.feature.Features;
import net.minecraft.command.CommandException;
import net.minecraft.util.ResourceLocation;

/** {@link Features#DISPLAY_COMMANDS}: {@code /stopwatch create|query|remove|restart <name>} measures real time. */
public final class StopwatchCommand extends ReadCommand {
	private static final int OPERATOR = 2;

	public StopwatchCommand() {
		super(Features.DISPLAY_COMMANDS, "stopwatch", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		String action = reader.choice("create", "query", "remove", "restart");
		reader.nextPart();
		if (!action.equals("create")) {
			reader.suggest(() -> Stopwatches.get().names());
		}
		ResourceLocation id = new ResourceLocation(reader.name());
		double scale = action.equals("query") && reader.hasNextPart() ? reader.decimal() : 1.0;
		reader.end();
		Stopwatches stopwatches = Stopwatches.get();
		switch (action) {
		case "create":
			if (!stopwatches.add(id)) {
				throw Replies.failure(source, "commands.version.stopwatch.already_exists", id.toString());
			}
			Replies.announce(source, "commands.version.stopwatch.create.success", id.toString());
			return 1;
		case "query":
			double seconds = stopwatches.seconds(source, id);
			Replies.announce(source, "commands.version.stopwatch.query", id.toString(), Double.toString(seconds));
			return (int) (seconds * scale);
		case "remove":
			if (!stopwatches.remove(id)) {
				throw Stopwatches.unknown(source, id);
			}
			Replies.announce(source, "commands.version.stopwatch.remove.success", id.toString());
			return 1;
		default:
			if (!stopwatches.restart(id)) {
				throw Stopwatches.unknown(source, id);
			}
			Replies.announce(source, "commands.version.stopwatch.restart.success", id.toString());
			return 1;
		}
	}
}
