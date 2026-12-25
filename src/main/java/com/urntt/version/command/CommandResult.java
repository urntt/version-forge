package com.urntt.version.command;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.command.CommandResultStats;

/**
 * The number that a command of 26.4.1 returns. A command of 1.8.9 tells several, of which this takes the one that says
 * most: what it was asked for, or else how many blocks, items, or entities it has changed.
 */
public final class CommandResult {
	private static final CommandResultStats.Type[] ORDER = {CommandResultStats.Type.QUERY_RESULT, CommandResultStats.Type.AFFECTED_BLOCKS,
			CommandResultStats.Type.AFFECTED_ITEMS, CommandResultStats.Type.AFFECTED_ENTITIES};

	/** How many successes the last command had, for whoever counts them, such as a command block; -1 if the game itself knows. */
	private static int successes = -1;

	private final Map<CommandResultStats.Type, Integer> values = new EnumMap<>(CommandResultStats.Type.class);

	private boolean isNone;

	/** For commands that may have none or several although the game sees them succeed once. */
	public static void setSuccesses(final int count) {
		successes = count;
	}

	/** Takes the number, which is only right for the command that has just ended. */
	public static int takeSuccesses() {
		int taken = successes;
		successes = -1;
		return taken;
	}

	void set(final CommandResultStats.Type type, final int amount) {
		this.values.put(type, amount);
	}

	/** Tells that the command, such as a function without {@code /return}, has no number at all. */
	public void setNone() {
		this.isNone = true;
	}

	public boolean isNone() {
		return this.isNone;
	}

	/** The number if the command was a success. */
	public int value() {
		for (CommandResultStats.Type type : ORDER) {
			Integer value = this.values.get(type);
			if (value != null) {
				return value;
			}
		}
		return 1;
	}
}
