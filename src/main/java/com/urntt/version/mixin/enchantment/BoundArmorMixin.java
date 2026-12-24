package com.urntt.version.mixin.enchantment;

import com.urntt.version.enchantment.NewerEnchantment;
import com.urntt.version.feature.Features;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#CURSES}: armor with the Curse of Binding stays on ({@code ArmorSlot.mayPickup}). */
@Mixin(Slot.class)
public abstract class BoundArmorMixin {
	@Shadow
	@Final
	private int slotIndex;
	@Shadow
	@Final
	public IInventory inventory;

	@Shadow
	public abstract ItemStack getStack();

	@Inject(method = "canTakeStack", at = @At("HEAD"), cancellable = true)
	private void version$keep(final EntityPlayer player, final CallbackInfoReturnable<Boolean> cir) {
		if (this.inventory instanceof InventoryPlayer && this.slotIndex >= ((InventoryPlayer) this.inventory).mainInventory.length
				&& this.slotIndex < this.inventory.getSizeInventory() && !player.capabilities.isCreativeMode
				&& NewerEnchantment.BINDING_CURSE.level(this.getStack(), player.worldObj) > 0) {
			cir.setReturnValue(false);
		}
	}
}
