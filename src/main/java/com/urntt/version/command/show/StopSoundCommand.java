package com.urntt.version.command.show;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.feature.Features;
import com.urntt.version.network.StopSoundPayload;
import com.urntt.version.network.VersionNetworking;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.entity.player.EntityPlayerMP;

/** {@link Features#DISPLAY_COMMANDS}: {@code /stopsound <players> [*|<source>] [<sound>]} ends sounds that play. */
public final class StopSoundCommand extends ReadCommand {
	private static final int OPERATOR = 2;
	private static final String ANY = "*";

	public StopSoundCommand() {
		super(Features.DISPLAY_COMMANDS, "stopsound", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		Selector selector = Selector.readPlayers(reader);
		// The names of the volumes in 1.8.9's options.
		String kind = reader.hasNextPart()
				? reader.choice(ANY, "ambient", "block", "hostile", "master", "music", "neutral", "player", "record", "weather") : ANY;
		String sound = reader.hasNextPart() ? reader.name() : "";
		reader.end();
		List<EntityPlayerMP> players = selector.needPlayers(source);
		StopSoundPayload payload = new StopSoundPayload(kind.equals(ANY) ? "" : kind, sound);
		players.forEach(player -> VersionNetworking.sendStopSound(player, payload));
		if (kind.equals(ANY)) {
			if (sound.isEmpty()) {
				Replies.announce(source, "commands.version.stopsound.success.sourceless.any");
			} else {
				Replies.announce(source, "commands.version.stopsound.success.sourceless.sound", sound);
			}
		} else if (sound.isEmpty()) {
			Replies.announce(source, "commands.version.stopsound.success.source.any", kind);
		} else {
			Replies.announce(source, "commands.version.stopsound.success.source.sound", sound, kind);
		}
		return players.size();
	}
}
