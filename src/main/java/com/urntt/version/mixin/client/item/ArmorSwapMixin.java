package com.urntt.version.mixin.client.item;

import com.urntt.version.client.item.InventorySwaps;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Where the player uses the armor they hold, see {@link InventorySwaps#putOn}. */
@Mixin(PlayerControllerMP.class)
public abstract class ArmorSwapMixin {
	@Inject(method = "sendUseItem", cancellable = true, at = @At("HEAD"))
	private void version$putOn(final EntityPlayer player, final World world, final ItemStack held,
			final CallbackInfoReturnable<Boolean> info) {
		if (InventorySwaps.putOn(player, held)) {
			info.setReturnValue(true);
		}
	}
}
