package com.urntt.version.mixin.survival;

import com.urntt.version.feature.Features;
import com.urntt.version.survival.Exhaustion;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#EXHAUSTION} of the Hunger effect. */
@Mixin(Potion.class)
public abstract class HungerMixin {
	@Redirect(method = "performEffect", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;addExhaustion(F)V"))
	private void version$exhaust(final EntityPlayer player, final float vanilla) {
		player.addExhaustion(Exhaustion.of(player, vanilla, Exhaustion.HUNGER));
	}
}
