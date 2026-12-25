package com.urntt.version.command.function;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.data.Range;
import com.urntt.version.feature.Features;
import com.urntt.version.text.ServerTexts;
import net.minecraft.command.CommandException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

/**
 * {@link Features#FUNCTION_COMMANDS}: {@code /random value|roll <range>} for everyone, and with named sequences, which can be
 * reset, for operators.
 */
public final class RandomCommand extends ReadCommand {
	private static final int OPERATOR = 2;
	private static final String ALL = "*";

	public RandomCommand() {
		super(Features.FUNCTION_COMMANDS, "random", 0);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		boolean isOperator = source.canCommandSenderUseCommand(OPERATOR, "random");
		String action = isOperator ? reader.choice("reset", "roll", "value") : reader.choice("roll", "value");
		reader.nextPart();
		if (action.equals("reset")) {
			return reset(source, reader);
		}
		Range range = Range.read(reader, true, false);
		ResourceLocation sequence = isOperator && reader.hasNextPart()
				? new ResourceLocation(reader.name(() -> RandomSequences.get().names())) : null;
		reader.end();
		int min = (int) Math.max(range.min(), Integer.MIN_VALUE);
		int max = (int) Math.min(range.max(), Integer.MAX_VALUE);
		long span = max - (long) min;
		if (span == 0) {
			throw Replies.failure(source, "commands.version.random.error.range_too_small");
		} else if (span >= Integer.MAX_VALUE) {
			throw Replies.failure(source, "commands.version.random.error.range_too_large");
		}
		int value = sequence == null ? MathHelper.getRandomIntegerInRange(source.getEntityWorld().rand, min, max)
				: RandomSequences.get().next(sequence, min, max);
		if (action.equals("roll")) {
			for (EntityPlayerMP player : MinecraftServer.getServer().getConfigurationManager().getPlayerList()) {
				player.addChatMessage(ServerTexts.translatable(player, "commands.version.random.roll", source.getDisplayName(), value, min, max));
			}
			MinecraftServer.getServer().addChatMessage(ServerTexts.translatable(MinecraftServer.getServer(), "commands.version.random.roll",
					source.getDisplayName(), value, min, max));
		} else {
			Replies.tell(source, "commands.version.random.sample.success", value);
		}
		return value;
	}

	private static int reset(final CommandSource source, final CommandReader reader) throws CommandException {
		reader.suggest(ALL);
		boolean isAll = reader.isNext(ALL);
		ResourceLocation sequence = isAll ? null : new ResourceLocation(reader.name(() -> RandomSequences.get().names()));
		boolean hasSalt = reader.hasNextPart();
		int salt = hasSalt ? reader.whole() : 0;
		boolean isWithWorldSeed = !hasSalt || !reader.hasNextPart() || reader.flag();
		boolean isWithName = !hasSalt || !reader.hasNextPart() || reader.flag();
		reader.end();
		RandomSequences sequences = RandomSequences.get();
		if (isAll) {
			if (hasSalt) {
				sequences.setStart(salt, isWithWorldSeed, isWithName);
			}
			int count = sequences.clear();
			Replies.tell(source, "commands.version.random.reset.all.success", count);
			return count;
		}
		if (hasSalt) {
			sequences.reset(sequence, salt, isWithWorldSeed, isWithName);
		} else {
			sequences.reset(sequence);
		}
		Replies.tell(source, "commands.version.random.reset.success", sequence.toString());
		return 1;
	}
}
