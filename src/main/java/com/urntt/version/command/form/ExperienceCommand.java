package com.urntt.version.command.form;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.Tally;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.feature.Features;
import net.minecraft.command.CommandException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S1FPacketSetExperience;
import net.minecraft.util.MathHelper;

/**
 * {@link Features#COMMAND_FORMS}: {@code /experience add|set <players> <number> [points|levels]} and
 * {@code /experience query <player> points|levels}. 1.8.9's {@code /xp} understands the same.
 */
public final class ExperienceCommand extends ReadCommand {
	static final String[] WORDS = {"add", "query", "set"};
	private static final int OPERATOR = 2;
	private static final String LEVELS = "levels";
	private static final String POINTS = "points";

	public ExperienceCommand() {
		super(Features.COMMAND_FORMS, "experience", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		return change(source, reader);
	}

	static int change(final CommandSource source, final CommandReader reader) throws CommandException {
		String action = reader.choice(WORDS);
		reader.nextPart();
		if (action.equals("query")) {
			Selector selector = Selector.readPlayer(reader);
			reader.nextPart();
			boolean isLevels = reader.choice(LEVELS, POINTS).equals(LEVELS);
			reader.end();
			EntityPlayerMP player = selector.needPlayers(source).get(0);
			int number = isLevels ? player.experienceLevel : MathHelper.floor_float(player.experience * player.xpBarCap());
			Replies.tell(source, isLevels ? "commands.version.experience.query.levels" : "commands.version.experience.query.points",
					player.getDisplayName(), number);
			return number;
		}
		Selector selector = Selector.readPlayers(reader);
		reader.nextPart();
		boolean isAdded = action.equals("add");
		int number = isAdded ? reader.whole() : reader.whole(0, Integer.MAX_VALUE);
		boolean isLevels = reader.hasNextPart() && reader.choice(LEVELS, POINTS).equals(LEVELS);
		reader.end();
		Tally tally = new Tally();
		for (EntityPlayerMP player : selector.needPlayers(source)) {
			tally.add(player.getDisplayName(), isAdded ? add(player, number, isLevels) : set(player, number, isLevels));
		}
		if (tally.isEmpty()) {
			throw Replies.failure(source, "commands.version.experience.set.points.invalid");
		}
		Replies.announce(source, key(isAdded, isLevels, tally.isOne()), number, tally.subject());
		return tally.total();
	}

	private static String key(final boolean isAdded, final boolean isLevels, final boolean isOne) {
		if (isAdded) {
			return isLevels ? isOne ? "commands.version.experience.add.levels.success.single" : "commands.version.experience.add.levels.success.multiple"
					: isOne ? "commands.version.experience.add.points.success.single" : "commands.version.experience.add.points.success.multiple";
		}
		return isLevels ? isOne ? "commands.version.experience.set.levels.success.single" : "commands.version.experience.set.levels.success.multiple"
				: isOne ? "commands.version.experience.set.points.success.single" : "commands.version.experience.set.points.success.multiple";
	}

	private static boolean add(final EntityPlayerMP player, final int number, final boolean isLevels) {
		if (isLevels) {
			player.addExperienceLevel(number);
		} else if (number >= 0) {
			player.addExperience(number);
		} else {
			take(player, -(long) number);
		}
		tell(player);
		return true;
	}

	/** Takes points, also those of whole levels, which 1.8.9 cannot do. */
	private static void take(final EntityPlayerMP player, final long points) {
		long left = points;
		int inLevel = Math.round(player.experience * player.xpBarCap());
		while (left > inLevel && player.experienceLevel > 0) {
			left -= inLevel;
			player.experienceLevel--;
			inLevel = player.xpBarCap();
		}
		player.experience = Math.max(inLevel - left, 0L) / (float) player.xpBarCap();
		player.experienceTotal = (int) Math.max(player.experienceTotal - points, 0L);
	}

	private static boolean set(final EntityPlayerMP player, final int number, final boolean isLevels) {
		if (isLevels) {
			player.experienceLevel = number;
		} else if (number >= player.xpBarCap()) {
			return false;
		} else {
			player.experience = number / (float) player.xpBarCap();
		}
		tell(player);
		return true;
	}

	/** The game only tells the player when the sum of all points changes. */
	private static void tell(final EntityPlayerMP player) {
		player.playerNetServerHandler.sendPacket(new S1FPacketSetExperience(player.experience, player.experienceTotal, player.experienceLevel));
	}
}
