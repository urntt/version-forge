package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemDye;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: cocoa beans on a tree, and sheep that are dyed. */
@Mixin(ItemDye.class)
public abstract class DyeSoundMixin {
	/** By now, {@code pos} is where the cocoa is. */
	@Inject(method = "onItemUse", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/world/World;setBlockState(Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;I)Z"))
	private void version$soundCocoa(final ItemStack stack, final EntityPlayer player, final World world, final BlockPos pos,
			final EnumFacing side, final float hitX, final float hitY, final float hitZ, final CallbackInfoReturnable<Boolean> cir) {
		MoreSounds.playPlacing(player, pos, Blocks.cocoa);
	}

	@Inject(method = "itemInteractionForEntity", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/passive/EntitySheep;setFleeceColor(Lnet/minecraft/item/EnumDyeColor;)V"))
	private void version$soundDyeing(final ItemStack stack, final EntityPlayer player, final EntityLivingBase sheep, final CallbackInfoReturnable<Boolean> cir) {
		MoreSounds.playBy(player, sheep.posX, sheep.posY, sheep.posZ, MoreSounds.DYE_USE, 1.0F, 1.0F);
	}
}
