package com.urntt.version.mixin.enchantment;

import com.urntt.version.enchantment.NewerEnchantment;
import com.urntt.version.feature.Features;
import com.urntt.version.hand.Offhand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#CURSES}: items with the Curse of Vanishing are gone when their owner dies
 * ({@code Player.destroyVanishingCursedItems}). Before the offhand drops its item.
 */
@Mixin(value = InventoryPlayer.class, priority = 900)
public abstract class VanishingItemsMixin {
	@Shadow
	public EntityPlayer player;

	@Inject(method = "dropAllItems", at = @At("HEAD"))
	private void version$vanish(final CallbackInfo info) {
		InventoryPlayer inventory = (InventoryPlayer) (Object) this;
		for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
			this.version$vanish(inventory, slot);
		}
		this.version$vanish(inventory, Offhand.SLOT);
	}

	@Unique
	private void version$vanish(final InventoryPlayer inventory, final int slot) {
		if (NewerEnchantment.VANISHING_CURSE.level(inventory.getStackInSlot(slot), this.player.worldObj) > 0) {
			inventory.setInventorySlotContents(slot, null);
		}
	}
}
