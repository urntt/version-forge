package com.urntt.version.mixin.block;

import com.urntt.version.block.Supports;
import com.urntt.version.feature.Features;
import net.minecraft.block.BlockLever;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#ATTACHING}: levers that end up on the ground. */
@Mixin(BlockLever.class)
public abstract class AttachedLeverMixin {
	@Redirect(method = "onBlockPlaced", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;doesBlockHaveSolidTopSurface(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/BlockPos;)Z"))
	private boolean version$holdTop(final IBlockAccess access, final BlockPos pos) {
		World world = (World) access;
		return Supports.isNewer(world) ? Supports.FULL.isGivenBy(world, pos, EnumFacing.UP) : World.doesBlockHaveSolidTopSurface(access, pos);
	}
}
