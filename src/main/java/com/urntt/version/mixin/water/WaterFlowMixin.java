package com.urntt.version.mixin.water;

import com.urntt.version.water.WaterFlow;
import com.urntt.version.water.Waterlogging;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDynamicLiquid;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Waterlogging}: how other water flows next to blocks with water in them, see {@link WaterFlow}. */
@Mixin(BlockDynamicLiquid.class)
public abstract class WaterFlowMixin {
	@Shadow
	protected abstract int checkAdjacentBlock(World world, BlockPos pos, int lowest);

	@Shadow
	private boolean isBlocked(final World world, final BlockPos pos, final IBlockState state) {
		throw new AssertionError();
	}

	@Shadow
	private boolean canFlowInto(final World world, final BlockPos pos, final IBlockState state) {
		throw new AssertionError();
	}

	@Unique
	private boolean version$isWater() {
		return ((Block) (Object) this).getMaterial() == Material.water;
	}

	@Unique
	private boolean version$isClosed(final World world, final BlockPos pos, final BlockPos beside) {
		return this.version$isWater() && Waterlogging.isIn(world, beside) && !WaterFlow.passes(world, pos, beside);
	}

	@Redirect(method = "updateTick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/block/BlockDynamicLiquid;checkAdjacentBlock(Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;I)I"))
	private int version$checkBeside(final BlockDynamicLiquid self, final World world, final BlockPos beside, final int lowest,
			final World sameWorld, final BlockPos pos, final IBlockState state, final Random random) {
		return this.version$isClosed(world, pos, beside) ? lowest : this.checkAdjacentBlock(world, beside, lowest);
	}

	@Redirect(method = "updateTick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/block/BlockDynamicLiquid;getLevel(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/BlockPos;)I"))
	private int version$checkAbove(final BlockDynamicLiquid self, final IBlockAccess blocks, final BlockPos above,
			final World world, final BlockPos pos, final IBlockState state, final Random random) {
		return this.version$isClosed(world, pos, above) ? -1 : ((LiquidLevelInvoker) self).version$level(blocks, above);
	}

	/** Below a new source has to be something solid or another source. */
	@Redirect(method = "updateTick", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private IBlockState version$checkBelow(final World world, final BlockPos below) {
		return this.version$isWater() ? Waterlogging.fluidAt(world, below) : world.getBlockState(below);
	}

	@Redirect(method = "updateTick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/block/BlockDynamicLiquid;isBlocked(Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;)Z"))
	private boolean version$checkWayDown(final BlockDynamicLiquid self, final World world, final BlockPos below, final IBlockState state) {
		return this.version$isClosedBelow(world, below, state);
	}

	@Redirect(method = {"getPossibleFlowDirections", "func_176374_a"}, at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/block/BlockDynamicLiquid;isBlocked(Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;)Z"))
	private boolean version$findWayDown(final BlockDynamicLiquid self, final World world, final BlockPos below, final IBlockState state) {
		return this.version$isClosedBelow(world, below, state);
	}

	@Unique
	private boolean version$isClosedBelow(final World world, final BlockPos below, final IBlockState state) {
		boolean isBlocked = this.isBlocked(world, below, state);
		return this.version$isWater() ? WaterFlow.isClosedFor(world, below, isBlocked) : isBlocked;
	}

	/** Rails have room for a source, so what flows no longer washes them away. */
	@Inject(method = "isBlocked", at = @At("HEAD"), cancellable = true)
	private void version$keepRails(final World world, final BlockPos pos, final IBlockState state, final CallbackInfoReturnable<Boolean> cir) {
		if (world.getBlockState(pos).getBlock() instanceof BlockRailBase && Waterlogging.isNewer(world)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "updateTick", at = @At("RETURN"))
	private void version$fillAround(final World world, final BlockPos pos, final IBlockState state, final Random random, final CallbackInfo info) {
		if (this.version$isWater() && Waterlogging.isNewer(world) && world.getBlockState(pos).getBlock().getMaterial() == Material.water
				&& !this.canFlowInto(world, pos.down(), world.getBlockState(pos.down()))) {
			WaterFlow.fillAround(world, pos);
		}
	}
}
