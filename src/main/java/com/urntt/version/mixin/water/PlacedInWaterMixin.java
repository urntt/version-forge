package com.urntt.version.mixin.water;

import com.urntt.version.water.Waterlogging;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Waterlogging}: a block that a player puts into a source keeps the water. */
@Mixin(ItemBlock.class)
public abstract class PlacedInWaterMixin {
	@Redirect(method = "placeBlockAt", remap = false, at = @At(value = "INVOKE", remap = true,
			target = "Lnet/minecraft/world/World;setBlockState(Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;I)Z"))
	private boolean version$keepWater(final World world, final BlockPos pos, final IBlockState state, final int flags) {
		return Waterlogging.place(world, pos, state, flags);
	}
}
