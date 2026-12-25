package com.urntt.version.client.entity;

import com.urntt.version.command.team.CollisionRule;
import com.urntt.version.command.team.TeamData;
import com.urntt.version.feature.Features;
import java.util.Collections;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.scoreboard.Team;

/** {@link Features#TEAM_COMMANDS}: what the server has told about which teams push whom. */
public final class TeamCollisions {
	private static Map<String, CollisionRule> rules = Collections.emptyMap();

	private TeamCollisions() {
	}

	public static void onTold(final Map<String, CollisionRule> told) {
		rules = told;
	}

	public static void reset() {
		rules = Collections.emptyMap();
	}

	/** Whether {@code pusher} can push {@code other}. */
	public static boolean allow(final Entity pusher, final Entity other) {
		if (rules.isEmpty()) {
			return true;
		}
		Team team = TeamData.teamOf(pusher);
		Team otherTeam = TeamData.teamOf(other);
		return CollisionRule.allow(rule(team), rule(otherTeam), team != null && team.isSameTeam(otherTeam));
	}

	private static CollisionRule rule(final Team team) {
		return team == null ? CollisionRule.ALWAYS : rules.getOrDefault(team.getRegisteredName(), CollisionRule.ALWAYS);
	}
}
