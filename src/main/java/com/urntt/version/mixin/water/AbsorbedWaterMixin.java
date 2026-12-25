package com.urntt.version.mixin.water;

import com.urntt.version.water.Waterlogging;
import net.minecraft.block.BlockSponge;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Waterlogging}: sponges also take the water out of blocks. */
@Mixin(BlockSponge.class)
public abstract class AbsorbedWaterMixin {
	@Redirect(method = "absorb", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private IBlockState version$findWater(final World world, final BlockPos pos) {
		return Waterlogging.fluidAt(world, pos);
	}

	@Redirect(method = "absorb", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;setBlockState(Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;I)Z"))
	private boolean version$absorb(final World world, final BlockPos pos, final IBlockState air, final int flags) {
		if (Waterlogging.isIn(world, pos)) {
			Waterlogging.remove(world, pos);
			return true;
		}
		return world.setBlockState(pos, air, flags);
	}
}
