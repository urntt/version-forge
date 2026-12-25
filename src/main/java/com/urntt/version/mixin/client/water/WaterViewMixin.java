package com.urntt.version.mixin.client.water;

import com.urntt.version.client.water.WaterView;
import com.urntt.version.water.Waterlogging;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockFluidRenderer;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Waterlogging}: water is drawn as if blocks with water next to it were water. */
@Mixin(BlockRendererDispatcher.class)
public abstract class WaterViewMixin {
	@Redirect(method = "renderBlock", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/BlockFluidRenderer;renderFluid(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/util/BlockPos;Lnet/minecraft/client/renderer/WorldRenderer;)Z"))
	private boolean version$seeWater(final BlockFluidRenderer fluids, final IBlockAccess blocks, final IBlockState state, final BlockPos pos,
			final WorldRenderer renderer) {
		return fluids.renderFluid(WaterView.around(blocks, pos), state, pos, renderer);
	}
}
