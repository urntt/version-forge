package com.urntt.version.mixin.block;

import com.urntt.version.block.BlockBoxes;
import com.urntt.version.feature.Features;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPistonMoving;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#BLOCK_BOXES}: blocks that a piston moves have the box of their own state. */
@Mixin(BlockPistonMoving.class)
public abstract class MovedBlockBoxMixin {
	@Redirect(method = "getBoundingBox", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/block/Block;getCollisionBoundingBox(Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;)Lnet/minecraft/util/AxisAlignedBB;"))
	private AxisAlignedBB version$setBox(final Block block, final World world, final BlockPos pos, final IBlockState state) {
		BlockBoxes.prepare(block, world, pos, state);
		return block.getCollisionBoundingBox(world, pos, state);
	}
}
