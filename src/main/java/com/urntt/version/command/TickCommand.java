package com.urntt.version.command;

import com.urntt.version.feature.Features;
import com.urntt.version.tick.ServerTicks;
import com.urntt.version.tick.Ticks;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;

/** {@link Features#TICK_COMMAND}: {@code /tick query, rate, freeze, unfreeze, step, sprint}. */
public final class TickCommand extends NewerCommand {
	private static final String QUERY = "query";
	private static final String RATE = "rate";
	private static final String STEP = "step";
	private static final String SPRINT = "sprint";
	private static final String FREEZE = "freeze";
	private static final String UNFREEZE = "unfreeze";
	private static final String STOP = "stop";
	private static final String KEY_PREFIX = "commands.version.tick.";
	/** Vanilla asks this level for commands such as {@code /stop} and one less for {@code /ban}. */
	private static final int ADMINISTRATOR = 3;
	private static final double MIN_RATE = 1.0;
	private static final double MAX_RATE = 10_000.0;
	private static final double TICKS_PER_SECOND = 20.0;
	private static final double TICKS_PER_DAY = 24_000.0;
	private static final double MILLISECOND = TimeUnit.MILLISECONDS.toNanos(1L);

	public TickCommand() {
		super(Features.TICK_COMMAND, "tick", ADMINISTRATOR);
	}

	@Override
	public void processCommand(final ICommandSender sender, final String[] args) throws CommandException {
		ServerTicks ticks = Ticks.server();
		String action = args.length == 0 ? "" : args[0];
		boolean stops = args.length == 2 && args[1].equals(STOP);
		if (args.length == 1 && action.equals(QUERY)) {
			query(sender, ticks);
		} else if (args.length == 2 && action.equals(RATE)) {
			ticks.setRate((float) parseDouble(args[1], MIN_RATE, MAX_RATE));
			Replies.announce(sender, KEY_PREFIX + "rate.success", oneDecimal(ticks.rate()));
		} else if (args.length == 1 && action.equals(FREEZE)) {
			if (ticks.isSprinting()) {
				ticks.endSprint(sender);
			}
			ticks.step(0);
			ticks.setFrozen(true);
			Replies.announce(sender, KEY_PREFIX + "status.frozen");
		} else if (args.length == 1 && action.equals(UNFREEZE)) {
			ticks.setFrozen(false);
			Replies.announce(sender, KEY_PREFIX + "status.running");
		} else if (stops && action.equals(STEP)) {
			if (ticks.steps() == 0) {
				throw Replies.failure(sender, KEY_PREFIX + "step.stop.fail");
			}
			ticks.step(0);
			Replies.announce(sender, KEY_PREFIX + "step.stop.success");
		} else if (args.length <= 2 && action.equals(STEP)) {
			int time = args.length == 1 ? 1 : parseTime(sender, args[1]);
			if (!ticks.isFrozen()) {
				throw Replies.failure(sender, KEY_PREFIX + "step.fail");
			}
			ticks.step(time);
			Replies.announce(sender, KEY_PREFIX + "step.success", time);
		} else if (stops && action.equals(SPRINT)) {
			if (!ticks.isSprinting()) {
				throw Replies.failure(sender, KEY_PREFIX + "sprint.stop.fail");
			}
			ticks.endSprint(sender);
			Replies.announce(sender, KEY_PREFIX + "sprint.stop.success");
		} else if (args.length == 2 && action.equals(SPRINT)) {
			int time = parseTime(sender, args[1]);
			if (ticks.isSprinting()) {
				Replies.announce(sender, KEY_PREFIX + "sprint.stop.success");
			}
			ticks.startSprint(time);
			Replies.announce(sender, KEY_PREFIX + "status.sprinting");
		} else {
			throw Replies.wrongUsage(sender, this.getCommandUsage(sender));
		}
	}

	/** A number of ticks, or of seconds or days with {@code s} or {@code d} after it. */
	private static int parseTime(final ICommandSender sender, final String text) throws CommandException {
		char unit = text.charAt(text.length() - 1);
		double factor = unit == 's' ? TICKS_PER_SECOND : unit == 'd' ? TICKS_PER_DAY : 1.0;
		String number = Character.isLetter(unit) ? text.substring(0, text.length() - 1) : text;
		if (Character.isLetter(unit) && unit != 't' && factor == 1.0) {
			throw Replies.failure(sender, KEY_PREFIX + "invalid_unit");
		}
		long ticks = Math.round(parseDouble(number) * factor);
		return parseInt(Long.toString(ticks), 1);
	}

	private static void query(final ICommandSender sender, final ServerTicks ticks) {
		long[] times = MinecraftServer.getServer().tickTimeArray.clone();
		double average = Arrays.stream(times).average().getAsDouble();
		String rate = oneDecimal(ticks.rate());
		if (ticks.isSprinting()) {
			Replies.tell(sender, KEY_PREFIX + "status.sprinting");
			Replies.tell(sender, KEY_PREFIX + "query.rate.reference", rate);
			Replies.tell(sender, KEY_PREFIX + "query.time.sprinting", millis(average));
		} else {
			Replies.tell(sender, KEY_PREFIX + (ticks.isFrozen() ? "status.frozen"
					: average > ticks.nanosPerTick() ? "status.lagging" : "status.running"));
			Replies.tell(sender, KEY_PREFIX + "query.rate", rate);
			Replies.tell(sender, KEY_PREFIX + "query.time", millis(average), millis(ticks.nanosPerTick()));
		}
		Arrays.sort(times);
		Replies.tell(sender, KEY_PREFIX + "query.percentiles", millis(times[times.length / 2]), millis(times[times.length * 95 / 100]),
				millis(times[times.length * 99 / 100]), times.length);
	}

	private static String millis(final double nanos) {
		return oneDecimal(nanos / MILLISECOND);
	}

	private static String oneDecimal(final double number) {
		return String.format(Locale.ROOT, "%.1f", number);
	}

	@Override
	public List<String> addTabCompletionOptions(final ICommandSender sender, final String[] args, final BlockPos pos) {
		if (args.length == 1) {
			return getListOfStringsMatchingLastWord(args, QUERY, RATE, STEP, SPRINT, UNFREEZE, FREEZE);
		}
		if (args.length != 2) {
			return null;
		}
		switch (args[0]) {
			case RATE:
				return getListOfStringsMatchingLastWord(args, "20");
			case STEP:
				return getListOfStringsMatchingLastWord(args, STOP, "1t", "1s");
			case SPRINT:
				return getListOfStringsMatchingLastWord(args, STOP, "60s", "1d", "3d");
			default:
				return null;
		}
	}
}
