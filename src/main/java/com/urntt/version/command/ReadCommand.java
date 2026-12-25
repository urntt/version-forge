package com.urntt.version.command;

import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.feature.Feature;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.BlockPos;

/** A newer command that reads its text part by part. What it reads is also what the game suggests to those who type it. */
public abstract class ReadCommand extends NewerCommand {
	protected ReadCommand(final Feature feature, final String name, final int permissionLevel) {
		super(feature, name, permissionLevel);
	}

	/**
	 * Reads everything up to {@link CommandReader#end}, which someone who still types never passes, and only then acts.
	 *
	 * @return the number that the command answers with
	 */
	protected abstract int run(CommandSource source, CommandReader reader) throws CommandException;

	@Override
	public final void processCommand(final ICommandSender sender, final String[] args) throws CommandException {
		CommandSource source = CommandSource.of(sender);
		source.setCommandStat(CommandResultStats.Type.QUERY_RESULT, this.run(source, new CommandReader(source, String.join(" ", args))));
	}

	@Override
	public final List<String> addTabCompletionOptions(final ICommandSender sender, final String[] args, final BlockPos pos) {
		return suggestions(this::run, sender, args, pos);
	}

	/** What could come next in what someone types. */
	public static List<String> suggestions(final Body command, final ICommandSender sender, final String[] args, final BlockPos pos) {
		CommandSource source = CommandSource.of(sender);
		CommandReader reader = CommandReader.suggesting(source, String.join(" ", args), pos);
		try {
			command.run(source, reader);
		} catch (CommandException e) {
			// It is not at its end yet.
		}
		return reader.suggestions();
	}

	/** What a command does. */
	@FunctionalInterface
	public interface Body {
		int run(CommandSource source, CommandReader reader) throws CommandException;
	}
}
