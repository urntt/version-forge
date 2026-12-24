package com.urntt.version.mixin.hand;

import com.urntt.version.hand.Offhand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.server.management.ItemInWorldManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Whoever sneaks only uses a block if both hands are empty ({@code ServerPlayerGameMode.useItemOn}). */
@Mixin(ItemInWorldManager.class)
public abstract class SneakingClickMixin {
	@Redirect(method = "activateBlockOrUseItem",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;getHeldItem()Lnet/minecraft/item/ItemStack;"))
	private ItemStack version$getHeldItem(final EntityPlayer player) {
		ItemStack main = player.getHeldItem();
		return main == null ? Offhand.usable(player) : main;
	}
}
