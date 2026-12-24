package com.urntt.version.mixin.boat;

import com.urntt.version.boat.BoatPlacement;
import com.urntt.version.boat.Boats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBoat;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Puts boats where {@link BoatPlacement} wants them. */
@Mixin(ItemBoat.class)
public abstract class BoatItemMixin {
	@Inject(method = "onItemRightClick", at = @At("HEAD"), cancellable = true)
	private void version$place(final ItemStack stack, final World world, final EntityPlayer player,
			final CallbackInfoReturnable<ItemStack> cir) {
		if (Boats.isNewer(world)) {
			BoatPlacement.use(stack, world, player);
			cir.setReturnValue(stack);
		}
	}
}
