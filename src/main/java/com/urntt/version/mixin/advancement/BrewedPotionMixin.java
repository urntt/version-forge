package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.Trigger;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells who takes a potion out of a brewing stand. */
@Mixin(targets = "net.minecraft.inventory.ContainerBrewingStand$Potion")
public abstract class BrewedPotionMixin {
	@Inject(method = "onPickupFromSlot", at = @At("HEAD"))
	private void version$noticePotion(final EntityPlayer player, final ItemStack stack, final CallbackInfo info) {
		if (stack.getItem() == Items.potionitem) {
			Trigger.BREWED_POTION.fire(player, stack);
		}
	}
}
