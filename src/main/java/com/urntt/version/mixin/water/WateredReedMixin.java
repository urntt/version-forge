package com.urntt.version.mixin.water;

import com.urntt.version.water.Waterlogging;
import net.minecraft.block.BlockReed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Waterlogging}: sugar cane grows next to blocks with water. The first block that vanilla looks at is the one below it. */
@Mixin(BlockReed.class)
public abstract class WateredReedMixin {
	@Redirect(method = "canPlaceBlockAt", at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private IBlockState version$findWater(final World world, final BlockPos pos) {
		return Waterlogging.fluidAt(world, pos);
	}
}
