package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@link NewerGameRule#PLAYERS_NETHER_PORTAL_DEFAULT_DELAY} and
 * {@link NewerGameRule#PLAYERS_NETHER_PORTAL_CREATIVE_DELAY}: how many ticks a player stands in a nether portal before it
 * takes them, normally 80, and 0 for one who cannot be hurt.
 */
@Mixin(EntityPlayer.class)
public abstract class PortalDelayMixin {
	@Inject(method = "getMaxInPortalTime", at = @At("HEAD"), cancellable = true)
	private void version$delay(final CallbackInfoReturnable<Integer> cir) {
		EntityPlayer self = (EntityPlayer) (Object) this;
		NewerGameRule rule = self.capabilities.disableDamage
				? NewerGameRule.PLAYERS_NETHER_PORTAL_CREATIVE_DELAY
				: NewerGameRule.PLAYERS_NETHER_PORTAL_DEFAULT_DELAY;
		cir.setReturnValue(rule.number(self.worldObj));
	}
}
