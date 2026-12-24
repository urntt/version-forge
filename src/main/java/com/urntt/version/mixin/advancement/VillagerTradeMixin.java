package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.EntityUse;
import com.urntt.version.advancement.Trigger;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.village.MerchantRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells who trades with a villager. */
@Mixin(EntityVillager.class)
public abstract class VillagerTradeMixin {
	@Shadow
	private EntityPlayer buyingPlayer;

	@Inject(method = "useRecipe", at = @At("RETURN"))
	private void version$noticeTrade(final MerchantRecipe recipe, final CallbackInfo info) {
		if (this.buyingPlayer != null) {
			Trigger.VILLAGER_TRADE.fire(this.buyingPlayer, new EntityUse((Entity) (Object) this, recipe.getItemToSell()));
		}
	}
}
