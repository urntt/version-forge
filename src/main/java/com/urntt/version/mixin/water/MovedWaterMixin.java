package com.urntt.version.mixin.water;

import com.urntt.version.water.Waterlogging;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Waterlogging}: the water in blocks that a piston moves or breaks is lost ({@code PistonBaseBlock.moveBlocks}). */
@Mixin(BlockPistonBase.class)
public abstract class MovedWaterMixin {
	@Unique
	private static final int version$WITH_NEIGHBORS = 3;

	@Redirect(method = "doMove", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;setBlockToAir(Lnet/minecraft/util/BlockPos;)Z"))
	private boolean version$leaveNoWater(final World world, final BlockPos pos) {
		return world.setBlockState(pos, Blocks.air.getDefaultState(), version$WITH_NEIGHBORS);
	}
}
