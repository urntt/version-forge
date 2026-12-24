package com.urntt.version.mixin.block;

import com.urntt.version.block.Supports;
import com.urntt.version.feature.Features;
import net.minecraft.block.BlockRailBase;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#ATTACHING}: rails, which only need the rim of a block ({@code BaseRailBlock.canSurvive}). */
@Mixin(BlockRailBase.class)
public abstract class AttachedRailMixin {
	@Redirect(method = {"canPlaceBlockAt", "onNeighborBlockChange"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;doesBlockHaveSolidTopSurface(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/BlockPos;)Z"))
	private boolean version$holdTop(final IBlockAccess access, final BlockPos pos) {
		World world = (World) access;
		return Supports.isNewer(world) ? Supports.RIGID.isGivenBy(world, pos, EnumFacing.UP) : World.doesBlockHaveSolidTopSurface(access, pos);
	}
}
