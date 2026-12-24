package com.urntt.version.mixin.block;

import com.urntt.version.block.Supports;
import com.urntt.version.feature.Features;
import net.minecraft.block.BlockLadder;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#ATTACHING}: ladders. */
@Mixin(BlockLadder.class)
public abstract class AttachedLadderMixin {
	@Redirect(method = {"canPlaceBlockAt", "canBlockStay"}, at = @At(value = "INVOKE", remap = false,
			target = "Lnet/minecraft/world/World;isSideSolid(Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/EnumFacing;Z)Z"))
	private boolean version$holdSide(final World world, final BlockPos pos, final EnumFacing side, final boolean fallback) {
		return Supports.isNewer(world) ? Supports.FULL.isGivenBy(world, pos, side) : world.isSideSolid(pos, side, fallback);
	}
}
