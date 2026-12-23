package com.urntt.version.mixin.block;

import com.urntt.version.block.BlockBoxFields;
import com.urntt.version.block.BlockBoxes;
import com.urntt.version.feature.Features;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#BLOCK_BOXES}: opens the box of a block to {@link BlockBoxes}. */
@Mixin(Block.class)
public abstract class BlockBoxMixin implements BlockBoxFields {
	@Shadow
	protected double minX;
	@Shadow
	protected double minY;
	@Shadow
	protected double minZ;
	@Shadow
	protected double maxX;
	@Shadow
	protected double maxY;
	@Shadow
	protected double maxZ;

	@Override
	public double version$rawSide(final int side) {
		switch (side) {
			case 0:
				return this.minX;
			case 1:
				return this.minY;
			case 2:
				return this.minZ;
			case 3:
				return this.maxX;
			case 4:
				return this.maxY;
			default:
				return this.maxZ;
		}
	}

	@Override
	public void version$rawSetSide(final int side, final double value) {
		switch (side) {
			case 0:
				this.minX = value;
				break;
			case 1:
				this.minY = value;
				break;
			case 2:
				this.minZ = value;
				break;
			case 3:
				this.maxX = value;
				break;
			case 4:
				this.maxY = value;
				break;
			default:
				this.maxZ = value;
				break;
		}
	}

	@Inject(method = "getCollisionBoundingBox", at = @At("HEAD"))
	private void version$setBox(final World world, final BlockPos pos, final IBlockState state,
			final CallbackInfoReturnable<AxisAlignedBB> cir) {
		Block block = (Block) (Object) this;
		if (BlockBoxes.isForgotten(block)) {
			BlockBoxes.prepare(block, world, pos, state);
		}
	}
}
