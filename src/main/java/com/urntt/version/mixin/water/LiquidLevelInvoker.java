package com.urntt.version.mixin.water;

import net.minecraft.block.BlockLiquid;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** How low a liquid is in a block, or -1 without it. */
@Mixin(BlockLiquid.class)
public interface LiquidLevelInvoker {
	@Invoker("getLevel")
	int version$level(IBlockAccess world, BlockPos pos);
}
