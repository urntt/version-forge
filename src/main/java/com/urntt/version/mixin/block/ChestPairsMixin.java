package com.urntt.version.mixin.block;

import com.urntt.version.VersionRules;
import com.urntt.version.block.ChestPairs;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#CHEST_PAIRS}, on both sides, because the client also places the chest. */
@Mixin(BlockChest.class)
public abstract class ChestPairsMixin {
	/** Anywhere, as other blocks. */
	@Inject(method = "canPlaceBlockAt", at = @At("HEAD"), cancellable = true)
	private void version$placeAnywhere(final World world, final BlockPos pos, final CallbackInfoReturnable<Boolean> cir) {
		if (ChestPairs.isNewer(world)) {
			cir.setReturnValue(world.getBlockState(pos).getBlock().isReplaceable(world, pos));
		}
	}

	@Inject(method = "onBlockPlaced", at = @At("HEAD"))
	private void version$startPlacing(final World world, final BlockPos pos, final EnumFacing side, final float hitX, final float hitY,
			final float hitZ, final int metadata, final EntityLivingBase placer, final CallbackInfoReturnable<IBlockState> cir) {
		if (ChestPairs.isNewer(world)) {
			ChestPairs.startPlacing(world, pos, side);
		}
	}

	/** 1.8.9 turns the chests around to go with the new one. */
	@Inject(method = "onBlockAdded", at = @At("HEAD"), cancellable = true)
	private void version$leaveOthers(final World world, final BlockPos pos, final IBlockState state, final CallbackInfo info) {
		if (ChestPairs.isNewer(world) && ChestPairs.isPlacing(world, pos)) {
			info.cancel();
		}
	}

	@Inject(method = "onBlockPlacedBy", at = @At("HEAD"), cancellable = true)
	private void version$place(final World world, final BlockPos pos, final IBlockState state, final EntityLivingBase placer,
			final ItemStack stack, final CallbackInfo info) {
		if (ChestPairs.isNewer(world)) {
			ChestPairs.place(world, pos, state, placer, stack);
			info.cancel();
		}
	}

	/** The other half of a large chest stays alone. */
	@Inject(method = "breakBlock", at = @At("HEAD"))
	private void version$leavePartner(final World world, final BlockPos pos, final IBlockState state, final CallbackInfo info) {
		int partner = ChestPairs.note(world, pos);
		if (partner >= 0) {
			BlockPos beside = pos.offset(EnumFacing.getHorizontal(partner));
			if (ChestPairs.note(world, beside) == EnumFacing.getHorizontal(partner).getOpposite().getHorizontalIndex()) {
				ChestPairs.note(world, beside, ChestPairs.SINGLE);
			}
		}
	}

	@Redirect(method = {"checkForSurroundingChests", "correctFacing"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private IBlockState version$seePartner(final World world, final BlockPos beside, final World sameWorld, final BlockPos pos, final IBlockState state) {
		return this.version$see(world, beside, pos);
	}

	@Redirect(method = "onBlockAdded", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private IBlockState version$turnPartner(final World world, final BlockPos beside, final World sameWorld, final BlockPos pos, final IBlockState state) {
		return this.version$see(world, beside, pos);
	}

	@Redirect(method = "getLockableContainer", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private IBlockState version$openPartner(final World world, final BlockPos beside, final World sameWorld, final BlockPos pos) {
		return this.version$see(world, beside, pos);
	}

	@Redirect(method = "setBlockBoundsBasedOnState", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/IBlockAccess;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private IBlockState version$reachPartner(final IBlockAccess world, final BlockPos beside, final IBlockAccess sameWorld, final BlockPos pos) {
		return this.version$see(world, beside, pos);
	}

	@Unique
	private IBlockState version$see(final IBlockAccess world, final BlockPos beside, final BlockPos pos) {
		boolean isNewer = world instanceof World ? ChestPairs.isNewer((World) world) : VersionRules.here(Features.CHEST_PAIRS) == GameVersion.V26_4_1;
		return isNewer ? ChestPairs.seen(world, beside, pos, (Block) (Object) this) : world.getBlockState(beside);
	}
}
