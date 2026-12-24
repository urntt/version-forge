package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.Trigger;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells who tames a horse. */
@Mixin(EntityHorse.class)
public abstract class HorseTameMixin {
	@Inject(method = "setTamedBy", at = @At("RETURN"))
	private void version$noticeTaming(final EntityPlayer player, final CallbackInfoReturnable<Boolean> info) {
		Trigger.TAME_ANIMAL.fire(player, (Entity) (Object) this);
	}
}
