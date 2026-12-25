package com.urntt.version.command.function;

import com.urntt.version.command.CommandResult;
import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.feature.Features;
import net.minecraft.command.CommandException;
import net.minecraft.server.MinecraftServer;

/** {@link Features#FUNCTION_COMMANDS}: {@code /return <number>|fail|run <command>} ends the function that it stands in. */
public final class ReturnCommand extends ReadCommand {
	private static final int OPERATOR = 2;

	public ReturnCommand() {
		super(Features.FUNCTION_COMMANDS, "return", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		if (reader.isNext("run")) {
			reader.nextPart();
			reader.suggestCommand(source);
			String command = reader.rest();
			reader.end();
			return runCommand(source, command);
		}
		boolean isFailure = reader.isNext("fail");
		if (!isFailure) {
			reader.suggest("fail", "run");
		}
		int value = isFailure ? 0 : reader.whole();
		reader.end();
		Functions.end(!isFailure, value);
		CommandResult.setSuccesses(isFailure ? 0 : 1);
		return value;
	}

	/** Gives back what comes of a command. If there are several, as with {@code /execute as @a}, the first one counts. */
	private static int runCommand(final CommandSource source, final String command) {
		Result result = new Result();
		CommandSource listening = source.withoutListeners().withListener((isSuccess, value) -> {
			if (!result.isKnown) {
				result.isKnown = true;
				result.isSuccess = isSuccess;
				result.value = value;
				Functions.end(isSuccess, value);
			}
		});
		Functions.setReturning(true);
		boolean isSuccess = MinecraftServer.getServer().getCommandManager().executeCommand(listening, command) > 0;
		Functions.setReturning(false);
		if (!result.isKnown && !listening.result().isNone()) {
			result.isSuccess = isSuccess;
			result.value = isSuccess ? listening.result().value() : 0;
		}
		Functions.end(result.isSuccess, result.value);
		CommandResult.setSuccesses(result.isSuccess ? 1 : 0);
		return result.value;
	}

	private static final class Result {
		private boolean isKnown;
		private boolean isSuccess;
		private int value;
	}
}
