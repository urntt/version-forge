package com.urntt.version.command.function;

import com.urntt.version.command.CommandResult;
import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.data.DataHolder;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.DataPath;
import com.urntt.version.command.parse.Snbt;
import com.urntt.version.feature.Features;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;

/**
 * {@link Features#FUNCTION_COMMANDS}: {@code /function <name>} runs all commands of a file, with what fills their gaps after the
 * name or in some data.
 */
public final class FunctionCommand extends ReadCommand {
	private static final int OPERATOR = 2;

	public FunctionCommand() {
		super(Features.FUNCTION_COMMANDS, "function", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		Functions.Called called = Functions.read(reader);
		Arguments arguments = reader.hasNextPart() ? readArguments(reader) : unused -> null;
		reader.end();
		List<CommandFunction> functions = called.need(source);
		if (functions.isEmpty()) {
			throw Replies.failure(source, "commands.version.function.scheduled.no_functions", Functions.name(called.id));
		}
		NBTTagCompound values = arguments.in(source);
		if (functions.size() == 1) {
			Replies.announce(source, "commands.version.function.scheduled.single", Functions.name(functions.get(0).id));
		} else {
			Replies.announce(source, "commands.version.function.scheduled.multiple",
					functions.stream().map(function -> Functions.name(function.id)).collect(Collectors.joining(", ")));
		}
		return runAll(source, functions, values);
	}

	private static Arguments readArguments(final CommandReader reader) throws CommandException {
		if (!reader.isNext("with")) {
			reader.suggest("with", "{");
			NBTTagCompound values = Snbt.readCompound(reader);
			return unused -> values;
		}
		reader.nextPart();
		DataHolder.Reference holder = DataHolder.read(reader);
		DataPath path = reader.hasNextPart() ? DataPath.read(reader) : null;
		return source -> {
			NBTTagCompound data = holder.in(source).get();
			NBTBase found = path == null ? data : path.needOne(source, data);
			if (!(found instanceof NBTTagCompound)) {
				throw Replies.failure(source, "commands.version.function.error.argument_not_compound", NBTBase.NBT_TYPES[found.getId()]);
			}
			return (NBTTagCompound) found;
		};
	}

	/** What fills the gaps, wherever the command runs. */
	@FunctionalInterface
	private interface Arguments {
		NBTTagCompound in(CommandSource source) throws CommandException;
	}

	private static int runAll(final CommandSource source, final List<CommandFunction> functions, final NBTTagCompound arguments)
			throws CommandException {
		boolean endsWithFirst = Functions.isReturning();
		Functions.Returned last = null;
		int sum = 0;
		for (CommandFunction function : functions) {
			Functions.Returned returned = Functions.run(source, function, arguments);
			if (returned == null) {
				continue;
			}
			Replies.tell(source, "commands.version.function.result", Functions.name(function.id), returned.value);
			last = returned;
			sum += returned.value;
			if (endsWithFirst) {
				break;
			}
		}
		if (last == null) {
			source.result().setNone();
		}
		// Several functions are a success together.
		CommandResult.setSuccesses(last != null && (last.isSuccess || functions.size() > 1 && !endsWithFirst) ? 1 : 0);
		return sum;
	}
}
