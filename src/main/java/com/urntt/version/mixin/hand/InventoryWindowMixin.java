package com.urntt.version.mixin.hand;

import com.urntt.version.hand.OffhandSlot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The {@link OffhandSlot} comes after those of 1.8.9, as in the newer game. */
@Mixin(ContainerPlayer.class)
public abstract class InventoryWindowMixin extends Container {
	@Inject(method = "<init>", at = @At("RETURN"))
	private void version$addOffhand(final InventoryPlayer inventory, final boolean isServer, final EntityPlayer player, final CallbackInfo info) {
		this.addSlotToContainer(new OffhandSlot(inventory));
	}
}
