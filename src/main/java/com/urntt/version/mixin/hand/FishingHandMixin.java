package com.urntt.version.mixin.hand;

import com.urntt.version.hand.Offhand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** A rod in the {@link Offhand} holds the hook as well. */
@Mixin(EntityFishHook.class)
public abstract class FishingHandMixin {
	@Redirect(method = "onUpdate",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;getCurrentEquippedItem()Lnet/minecraft/item/ItemStack;"))
	private ItemStack version$getRod(final EntityPlayer angler) {
		return Offhand.held(angler, Items.fishing_rod);
	}
}
