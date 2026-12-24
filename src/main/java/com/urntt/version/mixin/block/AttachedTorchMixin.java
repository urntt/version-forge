package com.urntt.version.mixin.block;

import com.urntt.version.block.Supports;
import com.urntt.version.feature.Features;
import net.minecraft.block.BlockTorch;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#ATTACHING}: torches at the sides of blocks, and on top of all that have a middle. */
@Mixin(BlockTorch.class)
public abstract class AttachedTorchMixin {
	@Redirect(method = {"canPlaceAt", "onBlockPlaced", "onNeighborChangeInternal"}, at = @At(value = "INVOKE", remap = false,
			target = "Lnet/minecraft/world/World;isSideSolid(Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/EnumFacing;Z)Z"))
	private boolean version$holdSide(final World world, final BlockPos pos, final EnumFacing side, final boolean fallback) {
		return Supports.isNewer(world) ? Supports.FULL.isGivenBy(world, pos, side) : world.isSideSolid(pos, side, fallback);
	}

	/** {@code Block.canSupportCenter}. */
	@Inject(method = "canPlaceOn", at = @At("HEAD"), cancellable = true)
	private void version$holdOnTop(final World world, final BlockPos pos, final CallbackInfoReturnable<Boolean> cir) {
		if (Supports.isNewer(world)) {
			cir.setReturnValue(Supports.CENTER.isGivenBy(world, pos, EnumFacing.UP));
		}
	}
}
