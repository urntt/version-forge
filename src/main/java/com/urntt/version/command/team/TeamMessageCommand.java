package com.urntt.version.command.team;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.feature.Features;
import com.urntt.version.text.ServerTexts;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.IChatComponent;

/** {@link Features#TEAM_COMMANDS}: {@code /teammsg} and {@code /tm}, which everyone can use to talk to their team only. */
public final class TeamMessageCommand extends ReadCommand {
	public TeamMessageCommand() {
		super(Features.TEAM_COMMANDS, "teammsg", 0);
	}

	@Override
	public List<String> getCommandAliases() {
		return Collections.singletonList("tm");
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		if (!reader.hasNext()) {
			throw Replies.wrongUsage(source, this.getCommandUsage(source));
		}
		String message = reader.rest();
		reader.end();
		Entity sender = source.needEntity();
		Team team = TeamData.teamOf(sender);
		if (!(team instanceof ScorePlayerTeam)) {
			throw Replies.failure(source, "commands.version.teammsg.failed.noteam");
		}
		List<EntityPlayerMP> receivers = MinecraftServer.getServer().getConfigurationManager().getPlayerList().stream()
				.filter(player -> player == sender || player.getTeam() == team).collect(Collectors.toList());
		// Only operators can name others by selectors, as in 1.8.9's /me and /say.
		IChatComponent text = CommandBase.getChatComponentFromNthArg(source, message.split(" ", -1), 0, !(sender instanceof EntityPlayer)
				|| source.canCommandSenderUseCommand(1, "teammsg"));
		for (EntityPlayerMP receiver : receivers) {
			IChatComponent title = TeamCommand.title((ScorePlayerTeam) team);
			title.getChatStyle().setChatClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/teammsg "))
					.setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, ServerTexts.translatable(receiver, "commands.version.teammsg.hover")));
			receiver.addChatMessage(ServerTexts.translatable(receiver,
					receiver == sender ? "commands.version.teammsg.sent" : "commands.version.teammsg.text", title, sender.getDisplayName(), text));
		}
		return receivers.size();
	}
}
