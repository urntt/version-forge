package com.urntt.version.mixin.water;

import com.urntt.version.water.WaterFlow;
import net.minecraft.block.BlockDynamicLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 1.8.9's ways to let water flow, which {@link WaterFlow} uses, too. */
@Mixin(BlockDynamicLiquid.class)
public interface FlowInvoker {
	@Invoker("canFlowInto")
	boolean version$canFlowInto(World world, BlockPos pos, IBlockState state);

	@Invoker("tryFlowInto")
	void version$flowInto(World world, BlockPos pos, IBlockState state, int level);

	@Invoker("isBlocked")
	boolean version$isBlocked(World world, BlockPos pos, IBlockState state);

	/** How far the nearest way down is from {@code pos}, where the water has come from {@code origin}. */
	@Invoker("func_176374_a")
	int version$wayDown(World world, BlockPos pos, int distance, EnumFacing origin);
}
