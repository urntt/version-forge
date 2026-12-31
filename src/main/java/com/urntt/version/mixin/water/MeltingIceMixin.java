package com.urntt.version.mixin.water;

import com.urntt.version.water.WaterLight;
import java.util.Random;
import net.minecraft.block.BlockIce;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link WaterLight}: ice is as bright inside as it takes light away, so it melts from the same light around it. */
@Mixin(BlockIce.class)
public abstract class MeltingIceMixin {
	@Redirect(method = "updateTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/BlockIce;getLightOpacity()I"))
	private int version$melt(final BlockIce block, final World world, final BlockPos pos, final IBlockState state, final Random random) {
		return WaterLight.opacity(world, block, block.getLightOpacity());
	}
}
