package com.urntt.version.mixin.client.water;

import com.urntt.version.water.Waterlogging;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Waterlogging}: water in blocks gives off drops and bubbles as other water. */
@Mixin(WorldClient.class)
public abstract class WaterAmbienceMixin {
	@Redirect(method = "doVoidFogParticles", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/block/Block;randomDisplayTick(Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;Ljava/util/Random;)V"))
	private void version$showWater(final Block block, final World world, final BlockPos pos, final IBlockState state, final Random random) {
		block.randomDisplayTick(world, pos, state, random);
		if (Waterlogging.isIn(world, pos)) {
			Blocks.water.randomDisplayTick(world, pos, Blocks.water.getDefaultState(), random);
		}
	}
}
