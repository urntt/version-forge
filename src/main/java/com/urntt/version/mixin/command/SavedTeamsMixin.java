package com.urntt.version.mixin.command;

import com.urntt.version.command.team.TeamData;
import com.urntt.version.feature.Features;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardSaveData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#TEAM_COMMANDS}: saves what a team has since newer versions with everything else about it. */
@Mixin(ScoreboardSaveData.class)
public abstract class SavedTeamsMixin {
	@Shadow
	private Scoreboard theScoreboard;

	@Inject(method = "func_96496_a", at = @At("RETURN"))
	private void version$write(final CallbackInfoReturnable<NBTTagList> cir) {
		NBTTagList teams = cir.getReturnValue();
		for (int index = 0; index < teams.tagCount(); index++) {
			TeamData.write(this.theScoreboard, teams.getCompoundTagAt(index));
		}
	}

	@Inject(method = "readTeams", at = @At("RETURN"))
	private void version$read(final NBTTagList teams, final CallbackInfo ci) {
		for (int index = 0; index < teams.tagCount(); index++) {
			TeamData.read(this.theScoreboard, teams.getCompoundTagAt(index));
		}
	}
}
