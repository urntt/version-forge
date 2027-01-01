package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.Trigger;
import com.urntt.version.recipe.KnownRecipes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.inventory.SlotCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells of what the server notices about a player itself. */
@Mixin(EntityPlayerMP.class)
public abstract class PlayerNewsMixin {
	@Unique
	private Entity version$vehicleBefore;

	/** The game asks for every slot that has changed since the last tick, also for all of them at the start. */
	@Inject(method = "sendSlotContents", at = @At("HEAD"))
	private void version$noticeItem(final Container window, final int index, final ItemStack stack, final CallbackInfo info) {
		Slot slot = window.getSlot(index);
		EntityPlayerMP self = (EntityPlayerMP) (Object) this;
		if (!(slot instanceof SlotCrafting) && slot.inventory == self.inventory) {
			Trigger.INVENTORY_CHANGED.fire(self, stack);
			KnownRecipes.of(self).onItem(stack);
		}
	}

	@Inject(method = {"onNewPotionEffect", "onChangedPotionEffect", "onFinishedPotionEffect"}, at = @At("RETURN"))
	private void version$noticeEffect(final CallbackInfo info) {
		Trigger.EFFECTS_CHANGED.fire((EntityPlayerMP) (Object) this, null);
	}

	@Inject(method = "trySleep", at = @At("RETURN"))
	private void version$noticeSleep(final BlockPos bed, final CallbackInfoReturnable<EntityPlayer.EnumStatus> info) {
		if (info.getReturnValue() == EntityPlayer.EnumStatus.OK) {
			Trigger.SLEPT_IN_BED.fire((EntityPlayerMP) (Object) this, null);
		}
	}

	@Inject(method = "mountEntity", at = @At("HEAD"))
	private void version$rememberVehicle(final Entity vehicle, final CallbackInfo info) {
		this.version$vehicleBefore = ((Entity) (Object) this).ridingEntity;
	}

	@Inject(method = "mountEntity", at = @At("RETURN"))
	private void version$noticeRide(final Entity vehicle, final CallbackInfo info) {
		Entity now = ((Entity) (Object) this).ridingEntity;
		if (now != null && now != this.version$vehicleBefore) {
			Trigger.STARTED_RIDING.fire((EntityPlayerMP) (Object) this, null);
		}
		this.version$vehicleBefore = null;
	}
}
