package com.urntt.version.mixin.client.water;

import com.urntt.version.water.Waterlogging;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Waterlogging}: whether the camera is under water, for its fog and view. */
@Mixin(ActiveRenderInfo.class)
public abstract class CameraInWaterMixin {
	@Redirect(method = "getBlockAtEntityViewpoint", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private static IBlockState version$findWater(final World world, final BlockPos pos) {
		return Waterlogging.fluidAt(world, pos);
	}
}
