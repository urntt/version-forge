package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.text.ServerTexts;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link NewerGameRule#PLAYERS_SLEEPING_PERCENTAGE}: above 100, a player who goes to bed learns that it will not help. */
@Mixin(EntityPlayer.class)
public abstract class TrySleepMixin {
	@Inject(method = "trySleep", at = @At("RETURN"))
	private void version$tellSleeper(final BlockPos bed, final CallbackInfoReturnable<EntityPlayer.EnumStatus> cir) {
		EntityPlayer self = (EntityPlayer) (Object) this;
		if (!self.worldObj.isRemote && cir.getReturnValue() == EntityPlayer.EnumStatus.OK
				&& NewerGameRule.PLAYERS_SLEEPING_PERCENTAGE.number(self.worldObj) > NewerGameRule.EVERYONE) {
			ServerTexts.showOnActionBar(self, ServerTexts.SLEEP_NOT_POSSIBLE);
		}
	}
}
