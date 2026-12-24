package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.Trigger;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells who tames a wolf. */
@Mixin(EntityWolf.class)
public abstract class WolfTameMixin {
	@Inject(method = "interact", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/passive/EntityWolf;setOwnerId(Ljava/lang/String;)V", shift = At.Shift.AFTER))
	private void version$noticeTaming(final EntityPlayer player, final CallbackInfoReturnable<Boolean> info) {
		Trigger.TAME_ANIMAL.fire(player, (Entity) (Object) this);
	}
}
