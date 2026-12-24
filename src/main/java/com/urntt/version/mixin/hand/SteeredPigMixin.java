package com.urntt.version.mixin.hand;

import com.urntt.version.hand.Offhand;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** A carrot on a stick in the {@link Offhand} steers a pig as well. */
@Mixin(EntityPig.class)
public abstract class SteeredPigMixin {
	@Redirect(method = "canBeSteered",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;getHeldItem()Lnet/minecraft/item/ItemStack;"))
	private ItemStack version$getStick(final EntityPlayer rider) {
		return Offhand.held(rider, Items.carrot_on_a_stick);
	}
}
