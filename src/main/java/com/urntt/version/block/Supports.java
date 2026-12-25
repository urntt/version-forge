package com.urntt.version.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockAnvil;
import net.minecraft.block.BlockBarrier;
import net.minecraft.block.BlockBeacon;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockBreakable;
import net.minecraft.block.BlockBrewingStand;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.BlockEndPortalFrame;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.BlockHopper;
import net.minecraft.block.BlockLeavesBase;
import net.minecraft.block.BlockLilyPad;
import net.minecraft.block.BlockSnow;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** {@link Features#ATTACHING}: which faces of blocks hold torches, levers, rails, and the like ({@code SupportType}). */
public enum Supports {
	/** The whole face. */
	FULL {
		@Override
		boolean needs(final int x, final int y) {
			return true;
		}
	},
	/** The middle, as for a torch on a fence. */
	CENTER {
		@Override
		boolean needs(final int x, final int y) {
			return isWithin(x, 7) && isWithin(y, 7);
		}
	},
	/** The rim, as for rails on a hopper. */
	RIGID {
		@Override
		boolean needs(final int x, final int y) {
			return !isWithin(x, 2) || !isWithin(y, 2);
		}
	};

	private static final int SIZE = 16;
	private static final int LAYERS_OF_FULL_SNOW = 8;
	private static final double TOLERANCE = 1.0E-5;
	private static final String VANILLA = "minecraft";

	/** Whether the pixel at ({@code x}, {@code y}) of a face has to be there. */
	abstract boolean needs(int x, int y);

	static boolean isWithin(final int pixel, final int rim) {
		return pixel >= rim && pixel < SIZE - rim;
	}

	/** Whether the feature decides about blocks in {@code world}. */
	public static boolean isNewer(final World world) {
		return VersionRules.version(Features.ATTACHING, world) == GameVersion.V26_4_1;
	}

	/** Whether {@code side} of the block at {@code pos} holds something in 26.4.1 ({@code BlockState.isFaceSturdy}). */
	public boolean isGivenBy(final World world, final BlockPos pos, final EnumFacing side) {
		IBlockState state = world.getBlockState(pos);
		Block block = state.getBlock();
		if (block instanceof BlockHopper || block instanceof BlockCauldron) {
			return this == RIGID && side == EnumFacing.UP;
		}
		if (block instanceof BlockAnvil) {
			return this == CENTER && side == EnumFacing.UP;
		}
		if (block instanceof BlockLeavesBase || block instanceof BlockBed || block instanceof BlockBrewingStand || block instanceof BlockLilyPad) {
			return false;
		}
		if (block instanceof BlockFarmland || block instanceof BlockEndPortalFrame) {
			return side == EnumFacing.DOWN;
		}
		if (block.isNormalCube(world, pos)) {
			return true;
		}
		if (!Block.blockRegistry.getNameForObject(block).getResourceDomain().equals(VANILLA)
				&& (world.isSideSolid(pos, side, false) || this == CENTER && block.canPlaceTorchOnTop(world, pos))) {
			// Other mods say so themselves.
			return true;
		}
		if (block instanceof BlockSnow && state.getValue(BlockSnow.LAYERS) == LAYERS_OF_FULL_SNOW) {
			return true;
		}
		return this.isCovered(boxes(world, pos, state), side);
	}

	/** What entities bump into, relative to the block. */
	private static List<AxisAlignedBB> boxes(final World world, final BlockPos pos, final IBlockState state) {
		List<AxisAlignedBB> boxes = new ArrayList<>();
		AxisAlignedBB around = new AxisAlignedBB(pos, pos.add(1, 1, 1)).expand(1.0, 1.0, 1.0);
		state.getBlock().addCollisionBoxesToList(world, pos, state, around, boxes, null);
		List<AxisAlignedBB> relative = new ArrayList<>();
		for (AxisAlignedBB box : boxes) {
			relative.add(box.offset(-pos.getX(), -pos.getY(), -pos.getZ()));
		}
		return relative;
	}

	/** Whether the parts of {@code boxes} that reach {@code side} of their block cover what is needed. */
	boolean isCovered(final List<AxisAlignedBB> boxes, final EnumFacing side) {
		boolean[] covered = new boolean[SIZE * SIZE];
		cover(covered, boxes, side);
		for (int pixel = 0; pixel < covered.length; pixel++) {
			if (!covered[pixel] && this.needs(pixel % SIZE, pixel / SIZE)) {
				return false;
			}
		}
		return true;
	}

	private static void cover(final boolean[] covered, final List<AxisAlignedBB> boxes, final EnumFacing side) {
		for (AxisAlignedBB box : boxes) {
			if (reaches(box, side)) {
				cover(covered, box, side.getAxis());
			}
		}
	}

	private static boolean reaches(final AxisAlignedBB box, final EnumFacing side) {
		switch (side) {
			case DOWN:
				return box.minY <= TOLERANCE;
			case UP:
				return box.maxY >= 1.0 - TOLERANCE;
			case NORTH:
				return box.minZ <= TOLERANCE;
			case SOUTH:
				return box.maxZ >= 1.0 - TOLERANCE;
			case WEST:
				return box.minX <= TOLERANCE;
			default:
				return box.maxX >= 1.0 - TOLERANCE;
		}
	}

	private static void cover(final boolean[] covered, final AxisAlignedBB box, final EnumFacing.Axis axis) {
		boolean isX = axis == EnumFacing.Axis.X;
		boolean isY = axis == EnumFacing.Axis.Y;
		for (int pixel = 0; pixel < covered.length; pixel++) {
			double across = (pixel % SIZE + 0.5) / SIZE;
			double along = (pixel / SIZE + 0.5) / SIZE;
			covered[pixel] |= across > (isX ? box.minZ : box.minX) && across < (isX ? box.maxZ : box.maxX)
					&& along > (isY ? box.minZ : box.minY) && along < (isY ? box.maxZ : box.maxY);
		}
	}

	/** Whether the block at {@code pos} and the one at its {@code side} leave nothing open between them ({@code Shapes.mergedFaceOccludes}). */
	public static boolean areClosed(final World world, final BlockPos pos, final EnumFacing side) {
		BlockPos beside = pos.offset(side);
		boolean[] covered = new boolean[SIZE * SIZE];
		cover(covered, boxes(world, pos, world.getBlockState(pos)), side);
		cover(covered, boxes(world, beside, world.getBlockState(beside)), side.getOpposite());
		for (boolean isCovered : covered) {
			if (!isCovered) {
				return false;
			}
		}
		return true;
	}

	/** Nearly the same for what is drawn, which knows less about the world: whether {@code side} is whole. */
	public static boolean isWhole(final IBlockAccess world, final BlockPos pos, final EnumFacing side) {
		Block block = world.getBlockState(pos).getBlock();
		return !(block instanceof BlockLeavesBase) && (block.isBlockNormalCube() || isClear(block) || block.isSideSolid(world, pos, side));
	}

	/** Glass and the like, which 1.8.9 does not take for whole blocks. */
	private static boolean isClear(final Block block) {
		return block instanceof BlockBreakable && block.getMaterial().blocksMovement() || block instanceof BlockBeacon || block instanceof BlockBarrier;
	}

	/** Whether redstone wire lies on the block at {@code pos} ({@code RedStoneWireBlock.canSurviveOn}). */
	public static boolean holdsWire(final World world, final BlockPos pos) {
		return FULL.isGivenBy(world, pos, EnumFacing.UP) || world.getBlockState(pos).getBlock() instanceof BlockHopper;
	}
}
