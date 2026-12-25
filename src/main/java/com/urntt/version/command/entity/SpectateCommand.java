package com.urntt.version.command.entity;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.Travel;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.feature.Features;
import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;

/** {@link Features#ENTITY_COMMANDS}: {@code /spectate [<entity> [<player>]]} lets a spectator look through someone's eyes. */
public final class SpectateCommand extends ReadCommand {
	private static final int OPERATOR = 2;

	public SpectateCommand() {
		super(Features.ENTITY_COMMANDS, "spectate", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		Selector target = null;
		Selector player = null;
		if (reader.hasNextPart()) {
			target = Selector.readOne(reader);
			player = reader.hasNextPart() ? Selector.readPlayer(reader) : null;
		}
		reader.end();
		return spectate(source, target == null ? null : target.needOne(source), player == null ? source.needPlayer() : player.needPlayers(source).get(0));
	}

	private static int spectate(final CommandSource source, final Entity target, final EntityPlayerMP player) throws CommandException {
		if (player == target) {
			throw Replies.failure(source, "commands.version.spectate.self");
		}
		if (!player.isSpectator()) {
			throw Replies.failure(source, "commands.version.spectate.not_spectator", player.getDisplayName());
		}
		if (target != null && target.worldObj != player.worldObj) {
			Travel.to(player, target.worldObj, target.getPositionVector(), target.rotationYaw, target.rotationPitch);
		}
		player.setSpectatingEntity(target);
		if (target == null) {
			Replies.tell(source, "commands.version.spectate.success.stopped");
		} else {
			Replies.tell(source, "commands.version.spectate.success.started", target.getDisplayName());
		}
		return 1;
	}
}
