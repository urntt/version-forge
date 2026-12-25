package com.urntt.version.command.team;

import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.Entity;
import net.minecraft.scoreboard.Team;

/** {@link Features#TEAM_COMMANDS}: whom the members of a team push, as in 26.4.1 ({@code Team.CollisionRule}). */
public enum CollisionRule {
	ALWAYS("always"), NEVER("never"), PUSH_OTHER_TEAMS("pushOtherTeams"), PUSH_OWN_TEAM("pushOwnTeam");

	private final String id;

	CollisionRule(final String id) {
		this.id = id;
	}

	public String id() {
		return this.id;
	}

	/** {@link #ALWAYS} for any other name. */
	static CollisionRule find(final String id) {
		for (CollisionRule rule : values()) {
			if (rule.id.equals(id)) {
				return rule;
			}
		}
		return ALWAYS;
	}

	/** Whether both rules let two entities push each other. */
	public static boolean allow(final CollisionRule rule, final CollisionRule other, final boolean isSameTeam) {
		if (rule == NEVER || other == NEVER) {
			return false;
		}
		// These two names of 26.4.1 say whom a team does not push.
		if (isSameTeam) {
			return rule != PUSH_OWN_TEAM && other != PUSH_OWN_TEAM;
		}
		return rule != PUSH_OTHER_TEAMS && other != PUSH_OTHER_TEAMS;
	}

	/** Whether the server, or on a client what it has told, lets {@code entity} push {@code other}. */
	public static boolean allows(final Entity entity, final Entity other) {
		if (entity.worldObj.isRemote) {
			return VersionMod.proxy.allowsPush(entity, other);
		}
		if (VersionRules.server(Features.TEAM_COMMANDS) != GameVersion.V26_4_1) {
			return true;
		}
		Team team = TeamData.teamOf(entity);
		Team otherTeam = TeamData.teamOf(other);
		return allow(TeamData.collisionRule(team), TeamData.collisionRule(otherTeam), team != null && team.isSameTeam(otherTeam));
	}
}
