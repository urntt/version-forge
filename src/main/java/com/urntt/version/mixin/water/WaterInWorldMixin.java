package com.urntt.version.mixin.water;

import com.urntt.version.water.WaterTicks;
import com.urntt.version.water.Waterlogging;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Waterlogging}: what is in water, what a removed block leaves, and that water flows when something next to it changes. */
@Mixin(World.class)
public abstract class WaterInWorldMixin {
	@Redirect(method = {"handleMaterialAcceleration", "isAnyLiquid", "isAABBInMaterial", "isMaterialInBB"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private IBlockState version$findWater(final World world, final BlockPos pos) {
		return Waterlogging.fluidAt(world, pos);
	}

	/** {@code Level.removeBlock}. */
	@Inject(method = "setBlockToAir", at = @At("HEAD"), cancellable = true)
	private void version$leaveWater(final BlockPos pos, final CallbackInfoReturnable<Boolean> cir) {
		World self = (World) (Object) this;
		if (Waterlogging.isIn(self, pos)) {
			cir.setReturnValue(self.setBlockState(pos, Blocks.flowing_water.getDefaultState()));
		}
	}

	/** {@code Level.destroyBlock}. */
	@Redirect(method = "destroyBlock", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;setBlockState(Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;I)Z"))
	private boolean version$leaveWaterOfDestroyed(final World world, final BlockPos pos, final IBlockState air, final int flags) {
		return world.setBlockState(pos, Waterlogging.isIn(world, pos) ? Blocks.flowing_water.getDefaultState() : air, flags);
	}

	@Inject(method = "notifyBlockOfStateChange", at = @At("HEAD"))
	private void version$flowAgain(final BlockPos pos, final Block source, final CallbackInfo info) {
		World self = (World) (Object) this;
		if (!self.isRemote) {
			WaterTicks.onNeighborChanged(self, pos);
		}
	}
}
