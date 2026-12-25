package com.urntt.version.command.form;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.Replies;
import com.urntt.version.command.Tally;
import com.urntt.version.command.Travel;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Coordinates;
import com.urntt.version.command.parse.Selector;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandResultStats;
import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * {@code /tp} after {@code /execute … run} and in functions. As in 26.4.1, it then starts from where the command runs, and
 * reaches other dimensions.
 */
final class TeleportForm {
	private static final double FARTHEST = 30000000.0;
	private static final double HIGHEST = 20000000.0;

	private TeleportForm() {
	}

	static void run(final CommandSource source, final String[] args) throws CommandException {
		if (args.length == 0 || args.length > 6) {
			throw Replies.wrongUsage(source, "commands.tp.usage");
		}
		CommandReader reader = new CommandReader(source, String.join(" ", args));
		boolean isWithTargets = args.length == 2 || args.length == 4 || args.length == 6;
		Selector targets = isWithTargets ? Selector.read(reader) : null;
		if (isWithTargets) {
			reader.nextPart();
		}
		Selector goal = args.length < 3 ? Selector.readOne(reader) : null;
		Coordinates place = goal == null ? Coordinates.read(reader) : null;
		Coordinates.Rotation rotation = place != null && reader.hasNextPart() ? Coordinates.Rotation.read(reader) : null;
		reader.end();
		List<Entity> entities = targets == null ? Collections.singletonList(source.needEntity()) : targets.need(source);
		Tally tally = new Tally();
		if (goal != null) {
			Entity other = goal.needOne(source);
			for (Entity entity : entities) {
				Travel.to(entity, other.worldObj, other.getPositionVector(), other.rotationYaw, other.rotationPitch);
				tally.add(entity.getDisplayName(), true);
			}
			Replies.announce(source, tally.isOne() ? "commands.version.teleport.success.entity.single"
					: "commands.version.teleport.success.entity.multiple", tally.subject(), other.getDisplayName());
		} else {
			World world = source.getEntityWorld();
			Vec3 position = place.at(source);
			if (Math.abs(position.xCoord) > FARTHEST || Math.abs(position.yCoord) > HIGHEST || Math.abs(position.zCoord) > FARTHEST) {
				throw Replies.failure(source, "commands.version.teleport.invalidPosition");
			}
			for (Entity entity : entities) {
				Travel.to(entity, world, position, rotation == null ? entity.rotationYaw : rotation.yaw(source),
						rotation == null ? entity.rotationPitch : rotation.pitch(source));
				tally.add(entity.getDisplayName(), true);
			}
			Replies.announce(source, tally.isOne() ? "commands.version.teleport.success.location.single"
					: "commands.version.teleport.success.location.multiple", tally.subject(), number(position.xCoord), number(position.yCoord),
					number(position.zCoord));
		}
		source.setCommandStat(CommandResultStats.Type.QUERY_RESULT, tally.total());
	}

	private static String number(final double coordinate) {
		return String.format(Locale.ROOT, "%f", coordinate);
	}
}
