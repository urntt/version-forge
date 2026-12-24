package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.EntityUse;
import com.urntt.version.advancement.Trigger;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells who does something with an entity, and what they had in the hand. */
@Mixin(EntityPlayer.class)
public abstract class EntityUseMixin {
	@Unique
	private ItemStack version$itemBeforeUse;

	@Inject(method = "interactWith", at = @At("HEAD"))
	private void version$rememberItem(final Entity target, final CallbackInfoReturnable<Boolean> info) {
		this.version$itemBeforeUse = ItemStack.copyItemStack(((EntityPlayer) (Object) this).getHeldItem());
	}

	@Inject(method = "interactWith", at = @At("RETURN"))
	private void version$noticeUse(final Entity target, final CallbackInfoReturnable<Boolean> info) {
		if (info.getReturnValue()) {
			Trigger.PLAYER_INTERACTED_WITH_ENTITY.fire((EntityPlayer) (Object) this, new EntityUse(target, this.version$itemBeforeUse));
		}
	}
}
