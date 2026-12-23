package com.urntt.version.mixin.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#FREE_TRAPDOOR}, on both sides, because the client checks the place before it tells the server. */
@Mixin(BlockTrapDoor.class)
public abstract class TrapdoorMixin {
	@Inject(method = "canPlaceBlockOnSide", cancellable = true, at = @At("HEAD"))
	private void version$placeAnywhere(final World world, final BlockPos pos, final EnumFacing side,
			final CallbackInfoReturnable<Boolean> info) {
		if (version$isFree(world)) {
			info.setReturnValue(true);
		}
	}

	/** Whether the block that a trapdoor is attached to holds it. */
	@Redirect(method = "onNeighborBlockChange", at = @At(value = "INVOKE", remap = false,
			target = "Lnet/minecraft/world/World;isSideSolid(Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/EnumFacing;Z)Z"))
	private boolean version$hold(final World world, final BlockPos pos, final EnumFacing side, final boolean fallback) {
		return version$isFree(world) || world.isSideSolid(pos, side, fallback);
	}

	/** 26.4.1: {@code TrapDoorBlock.getStateForPlacement}. */
	@Inject(method = "onBlockPlaced", cancellable = true, at = @At("RETURN"))
	private void version$place(final World world, final BlockPos pos, final EnumFacing side, final float hitX, final float hitY,
			final float hitZ, final int metadata, final EntityLivingBase placer, final CallbackInfoReturnable<IBlockState> info) {
		if (!version$isFree(world)) {
			return;
		}
		IBlockState state = info.getReturnValue();
		if (side.getAxis().isVertical()) {
			state = state.withProperty(BlockTrapDoor.FACING, placer.getHorizontalFacing().getOpposite())
					.withProperty(BlockTrapDoor.HALF, side == EnumFacing.UP ? BlockTrapDoor.DoorHalf.BOTTOM : BlockTrapDoor.DoorHalf.TOP);
		}
		info.setReturnValue(state.withProperty(BlockTrapDoor.OPEN, world.isBlockPowered(pos)));
	}

	@Unique
	private static boolean version$isFree(final World world) {
		return VersionRules.version(Features.FREE_TRAPDOOR, world) == GameVersion.V26_4_1;
	}
}
