package com.urntt.version.mixin.water;

import com.urntt.version.water.Waterlogging;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Waterlogging}: dispensers with an empty bucket take the water out of a block. */
@Mixin(targets = "net.minecraft.init.Bootstrap$11")
public abstract class DispensedBucketMixin {
	@Redirect(method = "dispenseStack", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private IBlockState version$findWater(final World world, final BlockPos pos) {
		return Waterlogging.canFill(world.getBlockState(pos), null) ? Waterlogging.fluidAt(world, pos) : world.getBlockState(pos);
	}

	@Redirect(method = "dispenseStack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;setBlockToAir(Lnet/minecraft/util/BlockPos;)Z"))
	private boolean version$takeWater(final World world, final BlockPos pos) {
		if (Waterlogging.isIn(world, pos)) {
			Waterlogging.remove(world, pos);
			return true;
		}
		return world.setBlockToAir(pos);
	}
}
