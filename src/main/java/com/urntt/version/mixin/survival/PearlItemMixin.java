package com.urntt.version.mixin.survival;

import com.urntt.version.survival.PearlCooldown;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.item.ItemEnderPearl;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Throwing an ender pearl with {@link PearlCooldown}, on both sides. */
@Mixin(ItemEnderPearl.class)
public abstract class PearlItemMixin {
	/** The slot of the player's inventory container that holds the first item of the hotbar. */
	@Unique
	private static final int version$HOTBAR = 36;

	@Inject(method = "onItemRightClick", cancellable = true, at = @At("HEAD"))
	private void version$wait(final ItemStack pearls, final World world, final EntityPlayer player,
			final CallbackInfoReturnable<ItemStack> info) {
		if (!PearlCooldown.applies(player) || !PearlCooldown.of(player).blocks(player)) {
			return;
		}
		if (player instanceof EntityPlayerMP && ((EntityPlayerMP) player).playerNetServerHandler != null) {
			// A client without the mod believes that it has thrown one.
			((EntityPlayerMP) player).sendSlotContents(player.inventoryContainer, version$HOTBAR + player.inventory.currentItem, pearls);
		}
		info.setReturnValue(pearls);
	}

	/** Vanilla only asks to keep creative players from throwing. */
	@Redirect(method = "onItemRightClick",
			at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/PlayerCapabilities;isCreativeMode:Z", opcode = Opcodes.GETFIELD))
	private boolean version$cannotThrow(final PlayerCapabilities capabilities, final ItemStack pearls, final World world,
			final EntityPlayer player) {
		return capabilities.isCreativeMode && !PearlCooldown.applies(player);
	}

	@Inject(method = "onItemRightClick", at = @At(value = "FIELD", target = "Lnet/minecraft/stats/StatList;objectUseStats:[Lnet/minecraft/stats/StatBase;"))
	private void version$start(final ItemStack pearls, final World world, final EntityPlayer player,
			final CallbackInfoReturnable<ItemStack> info) {
		if (PearlCooldown.applies(player)) {
			PearlCooldown.of(player).start(player);
			if (player.capabilities.isCreativeMode) {
				pearls.stackSize++;
			}
		}
	}
}
