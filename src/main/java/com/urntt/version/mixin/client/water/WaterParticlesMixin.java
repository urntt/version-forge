package com.urntt.version.mixin.client.water;

import com.urntt.version.water.Waterlogging;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.particle.EntityBubbleFX;
import net.minecraft.client.particle.EntitySuspendFX;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Waterlogging}: bubbles and what floats in the water also stay in blocks with water. */
@Mixin({EntityBubbleFX.class, EntitySuspendFX.class})
public abstract class WaterParticlesMixin {
	@Redirect(method = "onUpdate", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private IBlockState version$findWater(final World world, final BlockPos pos) {
		return Waterlogging.fluidAt(world, pos);
	}
}
