package com.urntt.version.mixin.client.hand;

import com.urntt.version.hand.Offhand;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Whoever sneaks only uses a block if both hands are empty ({@code MultiPlayerGameMode.performUseItemOn}). */
@Mixin(PlayerControllerMP.class)
public abstract class SneakingClickMixin {
	@Redirect(method = "onPlayerRightClick",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityPlayerSP;getHeldItem()Lnet/minecraft/item/ItemStack;"))
	private ItemStack version$getHeldItem(final EntityPlayerSP player) {
		ItemStack main = player.getHeldItem();
		return main == null ? Offhand.usable(player) : main;
	}
}
