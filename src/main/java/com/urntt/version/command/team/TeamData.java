package com.urntt.version.command.team;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

/** Reads and saves what teams have since newer versions. The names in saved worlds are those of 26.4.1. */
public final class TeamData {
	/** 1.8.9's clients refuse a server that sends them more. */
	static final int LONGEST_AFFIX = 16;
	static final int LONGEST_NAME = 32;
	/** Every color code starts with it. */
	private static final char CODE = '\u00a7';
	private static final String COLLISION_RULE = "CollisionRule";
	private static final String PREFIX = "version:Prefix";
	private static final String SUFFIX = "version:Suffix";

	private TeamData() {
	}

	/** Only living entities have teams in 1.8.9. */
	public static Team teamOf(final Entity entity) {
		return entity instanceof EntityLivingBase ? ((EntityLivingBase) entity).getTeam() : null;
	}

	/** Also right without a team. */
	static CollisionRule collisionRule(final Team team) {
		return team instanceof TeamExtras ? ((TeamExtras) team).version$collisionRule() : CollisionRule.ALWAYS;
	}

	/** Those of all teams that do not push everyone. */
	public static Map<String, CollisionRule> collisionRules(final Scoreboard scoreboard) {
		Map<String, CollisionRule> rules = new LinkedHashMap<>();
		if (VersionRules.server(Features.TEAM_COMMANDS) != GameVersion.V26_4_1) {
			return rules;
		}
		for (ScorePlayerTeam team : scoreboard.getTeams()) {
			if (collisionRule(team) != CollisionRule.ALWAYS) {
				rules.put(team.getRegisteredName(), collisionRule(team));
			}
		}
		return rules;
	}

	public static void write(final Scoreboard scoreboard, final NBTTagCompound saved) {
		TeamExtras extras = (TeamExtras) scoreboard.getTeam(saved.getString("Name"));
		if (extras == null) {
			return;
		}
		if (extras.version$collisionRule() != CollisionRule.ALWAYS) {
			saved.setString(COLLISION_RULE, extras.version$collisionRule().id());
		}
		if (extras.version$prefix() != null) {
			saved.setString(PREFIX, IChatComponent.Serializer.componentToJson(extras.version$prefix()));
		}
		if (extras.version$suffix() != null) {
			saved.setString(SUFFIX, IChatComponent.Serializer.componentToJson(extras.version$suffix()));
		}
	}

	public static void read(final Scoreboard scoreboard, final NBTTagCompound saved) {
		TeamExtras extras = (TeamExtras) scoreboard.getTeam(saved.getString("Name"));
		if (extras != null) {
			extras.version$setCollisionRule(CollisionRule.find(saved.getString(COLLISION_RULE)));
			extras.version$setAffixes(text(saved, PREFIX), text(saved, SUFFIX));
		}
	}

	private static IChatComponent text(final NBTTagCompound saved, final String key) {
		return saved.hasKey(key) ? IChatComponent.Serializer.jsonToComponent(saved.getString(key)) : null;
	}

	/**
	 * What 1.8.9 puts before a name: the color of the team for all of it, and again right before the name if the prefix has
	 * colors of its own.
	 */
	static String wirePrefix(final EnumChatFormatting color, final IChatComponent prefix) {
		String code = color.getColorIndex() < 0 ? "" : color.toString();
		String text = prefix == null ? "" : withCodes(prefix, code);
		return text.indexOf(CODE) < 0 ? code + text
				: code + text + (code.isEmpty() ? EnumChatFormatting.RESET : code);
	}

	/** What 1.8.9 puts after a name. The color must not reach what follows. */
	static String wireSuffix(final EnumChatFormatting color, final IChatComponent suffix) {
		String code = color.getColorIndex() < 0 ? "" : color.toString();
		String text = suffix == null ? "" : withCodes(suffix, code);
		boolean isColored = !code.isEmpty() || text.indexOf(CODE) >= 0;
		return text + (isColored ? EnumChatFormatting.RESET : "");
	}

	/** The text as 1.8.9 writes it, but with color codes only where something changes, because there is so little space. */
	static String withCodes(final IChatComponent text, final String teamColor) {
		StringBuilder all = new StringBuilder();
		String last = "";
		for (Object part : text) {
			IChatComponent component = (IChatComponent) part;
			String content = component.getUnformattedTextForChat();
			if (content.isEmpty()) {
				continue;
			}
			String codes = component.getChatStyle().getFormattingCode();
			if (!codes.equals(last)) {
				boolean hasColor = component.getChatStyle().getColor() != null;
				// A color ends everything before it.
				all.append(hasColor ? "" : teamColor.isEmpty() ? EnumChatFormatting.RESET.toString() : teamColor).append(codes);
				last = codes;
			}
			all.append(content);
		}
		return all.toString();
	}

	/** What a team has before the names of its members, as long as nothing else, such as 1.8.9's own command, has changed it. */
	static IChatComponent prefix(final ScorePlayerTeam team) {
		IChatComponent prefix = ((TeamExtras) team).version$prefix();
		return team.getColorPrefix().equals(wirePrefix(team.getChatFormat(), prefix)) ? prefix : null;
	}

	static IChatComponent suffix(final ScorePlayerTeam team) {
		IChatComponent suffix = ((TeamExtras) team).version$suffix();
		return team.getColorSuffix().equals(wireSuffix(team.getChatFormat(), suffix)) ? suffix : null;
	}
}
