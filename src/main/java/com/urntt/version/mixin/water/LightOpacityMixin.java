package com.urntt.version.mixin.water;

import com.urntt.version.water.WaterLight;
import net.minecraft.block.Block;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link WaterLight}, as light spreads from block to block. */
@Mixin(World.class)
public abstract class LightOpacityMixin {
	@Redirect(method = "getRawLight", at = @At(value = "INVOKE", remap = false,
			target = "Lnet/minecraft/block/Block;getLightOpacity(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/BlockPos;)I"))
	private int version$lightThrough(final Block block, final IBlockAccess world, final BlockPos pos) {
		return WaterLight.opacity((World) (Object) this, block, block.getLightOpacity(world, pos));
	}

	/** Where vanilla looks which blocks had their light from one that has become darker. */
	@Redirect(method = "checkLightFor", at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getLightOpacity()I"))
	private int version$lightLost(final Block block) {
		return WaterLight.opacity((World) (Object) this, block, block.getLightOpacity());
	}
}
