package com.urntt.version.command.team;

import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.util.IChatComponent;

/** What a team of 26.4.1 has besides what 1.8.9 knows. Every {@link ScorePlayerTeam} is one. */
public interface TeamExtras {
	CollisionRule version$collisionRule();

	void version$setCollisionRule(CollisionRule rule);

	/** What stands before the names of its members, apart from its color; null if no command has set it. */
	IChatComponent version$prefix();

	IChatComponent version$suffix();

	void version$setAffixes(IChatComponent prefix, IChatComponent suffix);
}
