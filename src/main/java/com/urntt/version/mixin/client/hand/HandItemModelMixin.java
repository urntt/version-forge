package com.urntt.version.mixin.client.hand;

import com.urntt.version.client.hand.DrawnHand;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.item.ItemStack;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Only the hand that uses a bow or a fishing rod shows that. */
@Mixin(RenderItem.class)
public abstract class HandItemModelMixin {
	@Unique
	private static final String RENDER = "renderItemModelForEntity";

	@Redirect(method = RENDER,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;getItemInUse()Lnet/minecraft/item/ItemStack;"))
	private ItemStack version$getItemInUse(final EntityPlayer player) {
		return DrawnHand.isUsed(player) ? player.getItemInUse() : null;
	}

	@Redirect(method = RENDER, at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;getItemInUseCount()I"))
	private int version$getUseCount(final EntityPlayer player) {
		return DrawnHand.useCount(player);
	}

	@Redirect(method = RENDER, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/entity/player/EntityPlayer;fishEntity:Lnet/minecraft/entity/projectile/EntityFishHook;"))
	private EntityFishHook version$getBobber(final EntityPlayer player) {
		return DrawnHand.bobber(player);
	}
}
