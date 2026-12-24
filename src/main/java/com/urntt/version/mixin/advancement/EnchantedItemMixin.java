package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.Enchanting;
import com.urntt.version.advancement.Trigger;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ContainerEnchantment;
import net.minecraft.inventory.IInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells who enchants something at an enchanting table. */
@Mixin(ContainerEnchantment.class)
public abstract class EnchantedItemMixin {
	@Shadow
	public IInventory tableInventory;

	@Inject(method = "enchantItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/player/EntityPlayer;triggerAchievement(Lnet/minecraft/stats/StatBase;)V"))
	private void version$noticeEnchantment(final EntityPlayer player, final int choice, final CallbackInfoReturnable<Boolean> info) {
		Trigger.ENCHANTED_ITEM.fire(player, new Enchanting(this.tableInventory.getStackInSlot(0), choice + 1));
	}
}
