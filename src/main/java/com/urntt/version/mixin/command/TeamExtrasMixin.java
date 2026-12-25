package com.urntt.version.mixin.command;

import com.urntt.version.command.team.CollisionRule;
import com.urntt.version.command.team.TeamExtras;
import com.urntt.version.feature.Features;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.util.IChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** {@link Features#TEAM_COMMANDS}: what a team has since newer versions. */
@Mixin(ScorePlayerTeam.class)
public abstract class TeamExtrasMixin implements TeamExtras {
	@Unique
	private CollisionRule version$rule = CollisionRule.ALWAYS;
	@Unique
	private IChatComponent version$before;
	@Unique
	private IChatComponent version$after;

	@Override
	public CollisionRule version$collisionRule() {
		return this.version$rule;
	}

	@Override
	public void version$setCollisionRule(final CollisionRule rule) {
		this.version$rule = rule;
	}

	@Override
	public IChatComponent version$prefix() {
		return this.version$before;
	}

	@Override
	public IChatComponent version$suffix() {
		return this.version$after;
	}

	@Override
	public void version$setAffixes(final IChatComponent prefix, final IChatComponent suffix) {
		this.version$before = prefix;
		this.version$after = suffix;
	}
}
