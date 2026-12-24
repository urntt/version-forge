package com.urntt.version.command;

import com.urntt.version.advancement.Advancements;
import com.urntt.version.feature.Features;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;

/** {@link Features#ADVANCEMENTS}: {@code /reload} reads the world's data packs again. */
public final class ReloadCommand extends NewerCommand {
	private static final int OPERATOR = 2;

	public ReloadCommand() {
		super(Features.ADVANCEMENTS, "reload", OPERATOR);
	}

	@Override
	public void processCommand(final ICommandSender sender, final String[] args) throws CommandException {
		if (args.length != 0) {
			throw Replies.wrongUsage(sender, this.getCommandUsage(sender));
		}
		Replies.announce(sender, "commands.version.reload.success");
		Advancements.reload();
	}
}
