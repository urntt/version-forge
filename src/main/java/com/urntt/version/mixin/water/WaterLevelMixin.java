package com.urntt.version.mixin.water;

import com.urntt.version.water.Waterlogging;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Waterlogging}: other water takes the water in blocks for a source, and lava hardens next to it. */
@Mixin(BlockLiquid.class)
public abstract class WaterLevelMixin {
	@Inject(method = "getLevel", at = @At("HEAD"), cancellable = true)
	private void version$findSource(final IBlockAccess world, final BlockPos pos, final CallbackInfoReturnable<Integer> cir) {
		if (((Block) (Object) this).getMaterial() == Material.water && Waterlogging.isIn(world, pos)) {
			cir.setReturnValue(0);
		}
	}

	@Redirect(method = "getFlowVector", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/IBlockAccess;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private IBlockState version$findCurrent(final IBlockAccess world, final BlockPos pos) {
		return ((Block) (Object) this).getMaterial() == Material.water ? Waterlogging.fluidAt(world, pos) : world.getBlockState(pos);
	}

	@Redirect(method = "checkForMixing", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private IBlockState version$findWater(final World world, final BlockPos pos) {
		return Waterlogging.fluidAt(world, pos);
	}
}
