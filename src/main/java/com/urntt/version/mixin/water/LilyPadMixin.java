package com.urntt.version.mixin.water;

import com.urntt.version.water.Waterlogging;
import net.minecraft.block.BlockLilyPad;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Waterlogging}: lily pads lie on blocks with water. */
@Mixin(BlockLilyPad.class)
public abstract class LilyPadMixin {
	@Redirect(method = "canBlockStay", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private IBlockState version$findWater(final World world, final BlockPos pos) {
		return Waterlogging.fluidAt(world, pos);
	}
}
