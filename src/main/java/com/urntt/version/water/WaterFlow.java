package com.urntt.version.water;

import com.urntt.version.block.Supports;
import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.mixin.water.FlowInvoker;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/**
 * How water flows out of blocks with water in them and into others, for {@link Waterlogging} ({@code FlowingFluid}). It
 * passes where the shapes of the two blocks leave something open, and only a source fits into a block.
 */
public final class WaterFlow {
	private static final int SOURCES_FOR_ANOTHER = 2;
	private static final int FALLING = 8;
	private static final int NEXT_TO_SOURCE = 1;
	private static final int FAR = 1000;

	private WaterFlow() {
	}

	/** Whether water passes between the block at {@code pos} and the one at its {@code side}. */
	public static boolean passes(final World world, final BlockPos pos, final EnumFacing side) {
		return !Supports.areClosed(world, pos, side);
	}

	/** Whether water passes between two blocks next to each other. */
	public static boolean passes(final World world, final BlockPos pos, final BlockPos beside) {
		return passes(world, pos, EnumFacing.getFacingFromVector(beside.getX() - pos.getX(), beside.getY() - pos.getY(), beside.getZ() - pos.getZ()));
	}

	/** Lets the water in the block at {@code pos} flow, as 1.8.9 does with a source. */
	static void flow(final World world, final BlockPos pos) {
		FlowInvoker water = (FlowInvoker) Blocks.flowing_water;
		BlockPos below = pos.down();
		IBlockState blockBelow = world.getBlockState(below);
		if (passes(world, pos, EnumFacing.DOWN) && water.version$canFlowInto(world, below, blockBelow)) {
			water.version$flowInto(world, below, blockBelow, FALLING);
			return;
		}
		for (EnumFacing side : directions(world, pos, water)) {
			BlockPos beside = pos.offset(side);
			water.version$flowInto(world, beside, world.getBlockState(beside), NEXT_TO_SOURCE);
		}
		fillAround(world, pos);
	}

	/** Where there is the shortest way down, or everywhere. */
	private static Set<EnumFacing> directions(final World world, final BlockPos pos, final FlowInvoker water) {
		Set<EnumFacing> nearest = EnumSet.noneOf(EnumFacing.class);
		int shortest = FAR;
		for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
			BlockPos beside = pos.offset(side);
			if (Waterlogging.isSource(world, beside) || water.version$isBlocked(world, beside, world.getBlockState(beside)) || !passes(world, pos, side)) {
				continue;
			}
			int way = isClosedBelow(world, beside, water) ? water.version$wayDown(world, beside, 1, side.getOpposite()) : 0;
			if (way < shortest) {
				nearest.clear();
				shortest = way;
			}
			if (way <= shortest) {
				nearest.add(side);
			}
		}
		return nearest;
	}

	private static boolean isClosedBelow(final World world, final BlockPos pos, final FlowInvoker water) {
		BlockPos below = pos.down();
		return isClosedFor(world, below, water.version$isBlocked(world, below, world.getBlockState(below)));
	}

	/** Whether water that falls onto the block at {@code below} stays above it, which vanilla thinks {@code isBlocked} says. */
	public static boolean isClosedFor(final World world, final BlockPos below, final boolean isBlocked) {
		return Waterlogging.isIn(world, below) ? !passes(world, below, EnumFacing.UP) : isBlocked;
	}

	/** Lets the water at {@code pos}, which does not flow down, become more in blocks that are also next to other sources. */
	public static void fillAround(final World world, final BlockPos pos) {
		for (EnumFacing side : EnumFacing.values()) {
			if (side != EnumFacing.UP) {
				BlockPos beside = pos.offset(side);
				if (Waterlogging.canFill(world.getBlockState(beside), null) && !Waterlogging.isIn(world, beside) && passes(world, pos, side)
						&& isBetweenSources(world, beside)) {
					Waterlogging.add(world, beside);
				}
			}
		}
	}

	private static boolean isBetweenSources(final World world, final BlockPos pos) {
		if (!NewerGameRule.WATER_SOURCE_CONVERSION.isOn(world)
				|| !world.getBlockState(pos.down()).getBlock().getMaterial().isSolid() && !Waterlogging.isSource(world, pos.down())) {
			return false;
		}
		int sources = 0;
		for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
			if (Waterlogging.isSource(world, pos.offset(side)) && passes(world, pos, side)) {
				sources++;
			}
		}
		return sources >= SOURCES_FOR_ANOTHER;
	}
}
