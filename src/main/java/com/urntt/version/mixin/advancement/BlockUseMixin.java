package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.BlockUse;
import com.urntt.version.advancement.Trigger;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tells who uses a block, or an item on one. In 1.8.9, blocks do not say whether they needed the item; they did if it has
 * changed.
 */
@Mixin(ItemInWorldManager.class)
public abstract class BlockUseMixin {
	@Unique
	private ItemStack version$itemBefore;
	@Unique
	private boolean version$isBlockAsked;
	@Unique
	private boolean version$isItemAsked;

	@Inject(method = "activateBlockOrUseItem", at = @At("HEAD"))
	private void version$rememberItem(final EntityPlayer player, final World world, final ItemStack stack, final BlockPos pos,
			final EnumFacing side, final float x, final float y, final float z, final CallbackInfoReturnable<Boolean> info) {
		this.version$itemBefore = ItemStack.copyItemStack(stack);
		this.version$isBlockAsked = false;
		this.version$isItemAsked = false;
	}

	@Inject(method = "activateBlockOrUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;onBlockActivated("
			+ "Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;"
			+ "Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/util/EnumFacing;FFF)Z"))
	private void version$askBlock(final CallbackInfoReturnable<Boolean> info) {
		this.version$isBlockAsked = true;
	}

	@Inject(method = "activateBlockOrUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;onItemUse("
			+ "Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;"
			+ "Lnet/minecraft/util/EnumFacing;FFF)Z"))
	private void version$askItem(final CallbackInfoReturnable<Boolean> info) {
		this.version$isItemAsked = true;
	}

	@Inject(method = "activateBlockOrUseItem", at = @At("RETURN"))
	private void version$noticeUse(final EntityPlayer player, final World world, final ItemStack stack, final BlockPos pos,
			final EnumFacing side, final float x, final float y, final float z, final CallbackInfoReturnable<Boolean> info) {
		if (info.getReturnValue()) {
			boolean isOfBlock = this.version$isBlockAsked && !this.version$isItemAsked
					&& ItemStack.areItemStacksEqual(this.version$itemBefore, player.getHeldItem());
			BlockUse use = new BlockUse(pos, world.getBlockState(pos), this.version$itemBefore);
			(isOfBlock ? Trigger.DEFAULT_BLOCK_USE : Trigger.ITEM_USED_ON_BLOCK).fire(player, use);
			Trigger.ANY_BLOCK_USE.fire(player, use);
		}
		this.version$itemBefore = null;
	}
}
