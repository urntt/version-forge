package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.EntityUse;
import com.urntt.version.advancement.Trigger;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells who pulls or catches something with a fishing rod. */
@Mixin(EntityFishHook.class)
public abstract class FishingMixin {
	@Shadow
	public EntityPlayer angler;
	@Shadow
	public Entity caughtEntity;

	@Inject(method = "handleHookRetraction", at = @At("HEAD"))
	private void version$noticePull(final CallbackInfoReturnable<Integer> info) {
		if (this.caughtEntity != null) {
			Trigger.FISHING_ROD_HOOKED.fire(this.angler, new EntityUse(this.caughtEntity, null));
		}
	}

	/** What bites is decided when the player pulls. */
	@Inject(method = "getFishingResult", at = @At("RETURN"))
	private void version$noticeCatch(final CallbackInfoReturnable<ItemStack> info) {
		Trigger.FISHING_ROD_HOOKED.fire(this.angler, new EntityUse((Entity) (Object) this, info.getReturnValue()));
	}
}
