package com.urntt.version.command.team;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.Tally;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.ScoreHolders;
import com.urntt.version.command.parse.TextReader;
import com.urntt.version.feature.Features;
import com.urntt.version.network.VersionNetworking;
import com.urntt.version.text.ServerTexts;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.event.HoverEvent;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

/** {@link Features#TEAM_COMMANDS}: {@code /team} for what 1.8.9 does with {@code /scoreboard teams}, and a few things more. */
public final class TeamCommand extends ReadCommand {
	private static final int OPERATOR = 2;
	private static final String RESET = "reset";

	public TeamCommand() {
		super(Features.TEAM_COMMANDS, "team", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		String action = reader.choice("add", "empty", "join", "leave", "list", "modify", "remove");
		switch (action) {
		case "add":
			return add(source, reader);
		case "join":
			return join(source, reader);
		case "leave":
			return leave(source, reader);
		case "modify":
			reader.nextPart();
			return modify(source, readTeam(source, reader), reader);
		case "list":
			ScorePlayerTeam listed = reader.hasNextPart() ? readTeam(source, reader) : null;
			reader.end();
			return listed == null ? listTeams(source) : listMembers(source, listed);
		default:
			reader.nextPart();
			ScorePlayerTeam team = readTeam(source, reader);
			reader.end();
			return action.equals("empty") ? empty(source, team) : remove(source, team);
		}
	}

	private static ScorePlayerTeam readTeam(final CommandSource source, final CommandReader reader) throws CommandException {
		reader.suggest(() -> ScoreHolders.scoreboard().getTeamNames());
		int start = reader.place();
		String name = reader.part();
		ScorePlayerTeam team = ScoreHolders.scoreboard().getTeam(name);
		if (team == null) {
			reader.goTo(start);
			throw reader.error("commands.version.team.not_found", name);
		}
		return team;
	}

	/** How messages call a team: its name in its color, with its id for those who point at it. */
	static IChatComponent title(final ScorePlayerTeam team) {
		IChatComponent title = ServerTexts.inBrackets(new ChatComponentText(team.getTeamName()));
		title.getChatStyle().setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ChatComponentText(team.getRegisteredName())))
				.setInsertion(team.getRegisteredName());
		if (team.getChatFormat().getColorIndex() >= 0) {
			title.getChatStyle().setColor(team.getChatFormat());
		}
		return title;
	}

	private static int add(final CommandSource source, final CommandReader reader) throws CommandException {
		reader.nextPart();
		String name = reader.part();
		IChatComponent title = reader.hasNextPart() ? TextReader.read(reader) : new ChatComponentText(name);
		reader.end();
		Scoreboard scoreboard = ScoreHolders.scoreboard();
		if (scoreboard.getTeam(name) != null) {
			throw Replies.failure(source, "commands.version.team.add.duplicate");
		}
		checkLength(source, name, TeamData.LONGEST_AFFIX);
		String shown = shown(source, title);
		ScorePlayerTeam team = scoreboard.createTeam(name);
		team.setTeamName(shown);
		Replies.announce(source, "commands.version.team.add.success", title(team));
		return scoreboard.getTeams().size();
	}

	/** The name of a team, which is only a text with color codes in 1.8.9. */
	private static String shown(final CommandSource source, final IChatComponent title) throws CommandException {
		String text = TeamData.withCodes(TextReader.resolve(source, title), "");
		checkLength(source, text, TeamData.LONGEST_NAME);
		return text;
	}

	private static void checkLength(final CommandSource source, final String text, final int most) throws CommandException {
		if (text.length() > most) {
			throw Replies.failure(source, "commands.version.team.too_long", most, text.length());
		}
	}

	private static int remove(final CommandSource source, final ScorePlayerTeam team) {
		Scoreboard scoreboard = ScoreHolders.scoreboard();
		scoreboard.removeTeam(team);
		Replies.announce(source, "commands.version.team.remove.success", title(team));
		return scoreboard.getTeams().size();
	}

	private static int empty(final CommandSource source, final ScorePlayerTeam team) throws CommandException {
		List<String> members = new ArrayList<>(team.getMembershipCollection());
		if (members.isEmpty()) {
			throw Replies.failure(source, "commands.version.team.empty.unchanged");
		}
		members.forEach(member -> ScoreHolders.scoreboard().removePlayerFromTeam(member, team));
		Replies.announce(source, "commands.version.team.empty.success", members.size(), title(team));
		return members.size();
	}

	private static int join(final CommandSource source, final CommandReader reader) throws CommandException {
		reader.nextPart();
		ScorePlayerTeam team = readTeam(source, reader);
		ScoreHolders.Reference members = reader.hasNextPart() ? ScoreHolders.readAll(reader) : null;
		reader.end();
		Collection<String> names = members == null ? Collections.singletonList(ScoreHolders.name(source.needEntity())) : members.in(source);
		Tally tally = new Tally();
		for (String name : names) {
			tally.add(name, ScoreHolders.scoreboard().addPlayerToTeam(name, team.getRegisteredName()));
		}
		if (tally.isOne()) {
			Replies.announce(source, "commands.version.team.join.success.single", tally.subject(), title(team));
		} else {
			Replies.announce(source, "commands.version.team.join.success.multiple", tally.subject(), title(team));
		}
		return tally.total();
	}

	private static int leave(final CommandSource source, final CommandReader reader) throws CommandException {
		reader.nextPart();
		ScoreHolders.Reference members = ScoreHolders.readAll(reader);
		reader.end();
		Tally tally = new Tally();
		for (String name : members.in(source)) {
			tally.add(name, ScoreHolders.scoreboard().removePlayerFromTeams(name));
		}
		if (tally.isEmpty()) {
			throw Replies.failure(source, "commands.version.team.leave.unchanged");
		}
		Replies.announce(source, tally.isOne() ? "commands.version.team.leave.success.single" : "commands.version.team.leave.success.multiple",
				tally.subject());
		return tally.total();
	}

	private static int listTeams(final CommandSource source) {
		Collection<ScorePlayerTeam> teams = ScoreHolders.scoreboard().getTeams();
		if (teams.isEmpty()) {
			Replies.tell(source, "commands.version.team.list.teams.empty");
		} else {
			Replies.tell(source, "commands.version.team.list.teams.success", teams.size(),
					Replies.list(teams.stream().map(TeamCommand::title).collect(Collectors.toList())));
		}
		return teams.size();
	}

	private static int listMembers(final CommandSource source, final ScorePlayerTeam team) {
		Collection<String> members = team.getMembershipCollection();
		if (members.isEmpty()) {
			Replies.tell(source, "commands.version.team.list.members.empty", title(team));
		} else {
			Replies.tell(source, "commands.version.team.list.members.success", title(team), members.size(),
					members.stream().sorted().collect(Collectors.joining(", ")));
		}
		return members.size();
	}

	// Options

	private static int modify(final CommandSource source, final ScorePlayerTeam team, final CommandReader reader) throws CommandException {
		reader.nextPart();
		String option = reader.choice("collisionRule", "color", "deathMessageVisibility", "displayName", "friendlyFire", "nametagVisibility", "prefix",
				"seeFriendlyInvisibles", "suffix");
		if (option.equals("prefix") || option.equals("suffix")) {
			IChatComponent text = reader.hasNextPart() ? TextReader.read(reader) : new ChatComponentText("");
			reader.end();
			setAffix(source, team, TextReader.resolve(source, text), option.equals("prefix"));
			return 1;
		}
		reader.nextPart();
		switch (option) {
		case "collisionRule":
			String rule = reader.choice(Arrays.stream(CollisionRule.values()).map(CollisionRule::id).toArray(String[]::new));
			reader.end();
			setCollisionRule(source, team, CollisionRule.find(rule));
			break;
		case "color":
			setColor(source, team, reader);
			break;
		case "displayName":
			IChatComponent title = TextReader.read(reader);
			reader.end();
			String shown = shown(source, title);
			check(source, !shown.equals(team.getTeamName()), "commands.version.team.option.name.unchanged");
			team.setTeamName(shown);
			Replies.announce(source, "commands.version.team.option.name.success", title(team));
			break;
		case "friendlyFire":
		case "seeFriendlyInvisibles":
			boolean isOn = reader.flag();
			reader.end();
			if (option.equals("friendlyFire")) {
				setFriendlyFire(source, team, isOn);
			} else {
				setFriendlySight(source, team, isOn);
			}
			break;
		default:
			Team.EnumVisible visibility = Team.EnumVisible.func_178824_a(reader.choice(Team.EnumVisible.func_178825_a()));
			reader.end();
			if (option.equals("nametagVisibility")) {
				check(source, team.getNameTagVisibility() != visibility, "commands.version.team.option.nametagVisibility.unchanged");
				team.setNameTagVisibility(visibility);
				Replies.announce(source, "commands.version.team.option.nametagVisibility.success", title(team), name(source, visibility));
			} else {
				check(source, team.getDeathMessageVisibility() != visibility, "commands.version.team.option.deathMessageVisibility.unchanged");
				team.setDeathMessageVisibility(visibility);
				Replies.announce(source, "commands.version.team.option.deathMessageVisibility.success", title(team), name(source, visibility));
			}
		}
		return 0;
	}

	private static void check(final CommandSource source, final boolean isChange, final String key) throws CommandException {
		if (!isChange) {
			throw Replies.failure(source, key);
		}
	}

	private static IChatComponent name(final CommandSource source, final Team.EnumVisible visibility) {
		switch (visibility) {
		case NEVER:
			return ServerTexts.translatable(source, "commands.version.team.visibility.never");
		case HIDE_FOR_OTHER_TEAMS:
			return ServerTexts.translatable(source, "commands.version.team.visibility.hideForOtherTeams");
		case HIDE_FOR_OWN_TEAM:
			return ServerTexts.translatable(source, "commands.version.team.visibility.hideForOwnTeam");
		default:
			return ServerTexts.translatable(source, "commands.version.team.visibility.always");
		}
	}

	private static IChatComponent name(final CommandSource source, final CollisionRule rule) {
		switch (rule) {
		case NEVER:
			return ServerTexts.translatable(source, "commands.version.team.collision.never");
		case PUSH_OTHER_TEAMS:
			return ServerTexts.translatable(source, "commands.version.team.collision.pushOtherTeams");
		case PUSH_OWN_TEAM:
			return ServerTexts.translatable(source, "commands.version.team.collision.pushOwnTeam");
		default:
			return ServerTexts.translatable(source, "commands.version.team.collision.always");
		}
	}

	private static void setCollisionRule(final CommandSource source, final ScorePlayerTeam team, final CollisionRule rule) throws CommandException {
		TeamExtras extras = (TeamExtras) team;
		check(source, extras.version$collisionRule() != rule, "commands.version.team.option.collisionRule.unchanged");
		extras.version$setCollisionRule(rule);
		// This tells the scoreboard that it has something to save.
		team.setTeamName(team.getTeamName());
		VersionNetworking.broadcastCollisions(MinecraftServer.getServer());
		Replies.announce(source, "commands.version.team.option.collisionRule.success", title(team), name(source, rule));
	}

	private static void setFriendlyFire(final CommandSource source, final ScorePlayerTeam team, final boolean isOn) throws CommandException {
		check(source, team.getAllowFriendlyFire() != isOn,
				isOn ? "commands.version.team.option.friendlyfire.alreadyEnabled" : "commands.version.team.option.friendlyfire.alreadyDisabled");
		team.setAllowFriendlyFire(isOn);
		Replies.announce(source, isOn ? "commands.version.team.option.friendlyfire.enabled" : "commands.version.team.option.friendlyfire.disabled",
				title(team));
	}

	private static void setFriendlySight(final CommandSource source, final ScorePlayerTeam team, final boolean isOn) throws CommandException {
		check(source, team.getSeeFriendlyInvisiblesEnabled() != isOn, isOn ? "commands.version.team.option.seeFriendlyInvisibles.alreadyEnabled"
				: "commands.version.team.option.seeFriendlyInvisibles.alreadyDisabled");
		team.setSeeFriendlyInvisiblesEnabled(isOn);
		Replies.announce(source, isOn ? "commands.version.team.option.seeFriendlyInvisibles.enabled"
				: "commands.version.team.option.seeFriendlyInvisibles.disabled", title(team));
	}

	private static void setColor(final CommandSource source, final ScorePlayerTeam team, final CommandReader reader) throws CommandException {
		List<String> colors = new ArrayList<>(EnumChatFormatting.getValidValues(true, false));
		String name = reader.choice(colors.toArray(new String[0]));
		reader.end();
		EnumChatFormatting color = EnumChatFormatting.getValueByName(name);
		check(source, team.getChatFormat() != color, "commands.version.team.option.color.unchanged");
		show(source, team, color, TeamData.prefix(team), TeamData.suffix(team));
		if (name.equals(RESET)) {
			Replies.announce(source, "commands.version.team.option.color.clear.success", title(team));
		} else {
			Replies.announce(source, "commands.version.team.option.color.success", title(team), name);
		}
	}

	private static void setAffix(final CommandSource source, final ScorePlayerTeam team, final IChatComponent text, final boolean isPrefix)
			throws CommandException {
		show(source, team, team.getChatFormat(), isPrefix ? text : TeamData.prefix(team), isPrefix ? TeamData.suffix(team) : text);
		Replies.tell(source, isPrefix ? "commands.version.team.option.prefix.success" : "commands.version.team.option.suffix.success", text);
	}

	private static void show(final CommandSource source, final ScorePlayerTeam team, final EnumChatFormatting color, final IChatComponent prefix,
			final IChatComponent suffix) throws CommandException {
		String before = TeamData.wirePrefix(color, prefix);
		String after = TeamData.wireSuffix(color, suffix);
		checkLength(source, before, TeamData.LONGEST_AFFIX);
		checkLength(source, after, TeamData.LONGEST_AFFIX);
		((TeamExtras) team).version$setAffixes(prefix, suffix);
		team.setChatFormat(color);
		team.setNamePrefix(before);
		team.setNameSuffix(after);
	}
}
