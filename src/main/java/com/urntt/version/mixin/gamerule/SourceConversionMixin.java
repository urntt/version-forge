package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDynamicLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * {@link NewerGameRule#WATER_SOURCE_CONVERSION} and {@link NewerGameRule#LAVA_SOURCE_CONVERSION}: whether flowing water or
 * lava between two sources becomes a source, which 1.8.9 decides by comparing the liquid with water.
 */
@Mixin(BlockDynamicLiquid.class)
public abstract class SourceConversionMixin {
	@Redirect(method = "updateTick", at = @At(value = "FIELD", ordinal = 0,
			target = "Lnet/minecraft/block/material/Material;water:Lnet/minecraft/block/material/Material;"))
	private Material version$convertible(final World world, final BlockPos pos, final IBlockState state, final Random random) {
		Material liquid = ((Block) (Object) this).getMaterial();
		NewerGameRule rule = liquid == Material.water
				? NewerGameRule.WATER_SOURCE_CONVERSION
				: NewerGameRule.LAVA_SOURCE_CONVERSION;
		return rule.isOn(world) ? liquid : null;
	}
}
