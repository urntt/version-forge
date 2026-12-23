package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.gamerule.SleepingPlayers;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@link NewerGameRule#PLAYERS_SLEEPING_PERCENTAGE}: with 100, 1.8.9's own rule applies, by which a spectator keeps the night
 * from being skipped. With any other number, that share of the players who are not spectators has to sleep.
 * {@link NewerGameRule#DO_WEATHER_CYCLE} also keeps a skipped night from ending the rain.
 */
@Mixin(WorldServer.class)
public abstract class SleepingMixin {
	@Shadow
	@Final
	private MinecraftServer mcServer;
	@Unique
	private SleepingPlayers version$sleepers = SleepingPlayers.NONE;

	/** Tells the players who sleeps. The count that 1.8.9 makes here stays, in case the rule is changed back. */
	@Inject(method = "updateAllPlayersSleepingFlag", at = @At("RETURN"))
	private void version$announceSleepers(final CallbackInfo ci) {
		World self = (World) (Object) this;
		int percentage = NewerGameRule.PLAYERS_SLEEPING_PERCENTAGE.number(self);
		SleepingPlayers before = this.version$sleepers;
		this.version$sleepers = SleepingPlayers.count(self.playerEntities);
		if (percentage != NewerGameRule.EVERYONE) {
			this.version$sleepers.announce(before, percentage, self.playerEntities, this.mcServer);
		}
	}

	@Inject(method = "areAllPlayersAsleep", at = @At("HEAD"), cancellable = true)
	private void version$skipNight(final CallbackInfoReturnable<Boolean> cir) {
		World self = (World) (Object) this;
		int percentage = NewerGameRule.PLAYERS_SLEEPING_PERCENTAGE.number(self);
		if (percentage != NewerGameRule.EVERYONE) {
			cir.setReturnValue(SleepingPlayers.countFullyAsleep(self.playerEntities).areEnough(percentage));
		}
	}

	@Inject(method = "resetRainAndThunder", at = @At("HEAD"), cancellable = true)
	private void version$keepWeather(final CallbackInfo ci) {
		if (!NewerGameRule.DO_WEATHER_CYCLE.isOn((World) (Object) this)) {
			ci.cancel();
		}
	}
}
