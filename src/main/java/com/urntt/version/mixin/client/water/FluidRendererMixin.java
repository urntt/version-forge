package com.urntt.version.mixin.client.water;

import com.urntt.version.client.water.WaterView;
import com.urntt.version.water.Waterlogging;
import net.minecraft.block.BlockLiquid;
import net.minecraft.client.renderer.BlockFluidRenderer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Waterlogging}: a slab or stairs hide the bottom of the water in them. */
@Mixin(BlockFluidRenderer.class)
public abstract class FluidRendererMixin {
	@Redirect(method = "renderFluid", at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/block/BlockLiquid;shouldSideBeRendered(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/BlockPos;Lnet/minecraft/util/EnumFacing;)Z"))
	private boolean version$hideBottom(final BlockLiquid liquid, final IBlockAccess blocks, final BlockPos below, final EnumFacing down) {
		return liquid.shouldSideBeRendered(blocks, below, down) && !(blocks instanceof WaterView && ((WaterView) blocks).isCoveredBelow(below.up()));
	}
}
