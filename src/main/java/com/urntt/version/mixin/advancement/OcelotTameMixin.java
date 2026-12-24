package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.Trigger;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells who tames an ocelot. */
@Mixin(EntityOcelot.class)
public abstract class OcelotTameMixin {
	@Inject(method = "interact", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/passive/EntityOcelot;setOwnerId(Ljava/lang/String;)V", shift = At.Shift.AFTER))
	private void version$noticeTaming(final EntityPlayer player, final CallbackInfoReturnable<Boolean> info) {
		Trigger.TAME_ANIMAL.fire(player, (Entity) (Object) this);
	}
}
