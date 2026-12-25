package com.urntt.version.command;

import java.util.List;
import net.minecraft.command.CommandException;

/** A part of {@code /execute} that makes any number of sources out of one. */
@FunctionalInterface
interface ExecuteStep {
	void apply(CommandSource source, List<CommandSource> next) throws CommandException;

	/** Whether the command may run several times from here on. Nobody is told of the mistakes of one of many. */
	default boolean isFork() {
		return true;
	}
}
