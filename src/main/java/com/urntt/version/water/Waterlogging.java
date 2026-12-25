package com.urntt.version.water;

import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.water.ChunkCacheAccessor;
import java.util.Arrays;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBarrier;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockEnderChest;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockPane;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockSign;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.BlockWall;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

/**
 * {@link Features#WATERLOGGING}: blocks with a source of water in them. 26.4.1 has a property of the block's state for that,
 * for which 1.8.9 has no room, so each chunk keeps the places.
 */
public final class Waterlogging {
	/** How high a source without water above it reaches. */
	private static final double SURFACE = 8.0 / 9.0;
	private static final int[] NOWHERE = {};
	private static final IBlockState WATER = Blocks.water.getDefaultState();

	private Waterlogging() {
	}

	public static boolean isNewer(final World world) {
		return VersionRules.version(Features.WATERLOGGING, world) == GameVersion.V26_4_1;
	}

	/** Whether water fits into a block, as those with 26.4.1's {@code SimpleWaterloggedBlock} that 1.8.9 also has. */
	public static boolean canHold(final IBlockState state) {
		Block block = state.getBlock();
		if (block instanceof BlockSlab) {
			return !((BlockSlab) block).isDouble();
		}
		return block instanceof BlockStairs || block instanceof BlockFence || block instanceof BlockPane || block instanceof BlockWall
				|| block instanceof BlockLadder || block instanceof BlockTrapDoor || block instanceof BlockSign || block instanceof BlockChest
				|| block instanceof BlockEnderChest || block instanceof BlockRailBase || block instanceof BlockLeaves || block instanceof BlockBarrier;
	}

	/** Whether {@code user}, or a dispenser if it is null, pours water into and out of a block: only creative mode does with barriers. */
	public static boolean canFill(final IBlockState state, final EntityPlayer user) {
		return canHold(state) && (!(state.getBlock() instanceof BlockBarrier) || user != null && user.capabilities.isCreativeMode);
	}

	/** Whether there is water in the block at {@code pos}, which is something else. */
	public static boolean isIn(final IBlockAccess access, final BlockPos pos) {
		return isIn(world(access), access, pos);
	}

	private static boolean isIn(final World world, final IBlockAccess access, final BlockPos pos) {
		return world != null && canHold(access.getBlockState(pos)) && isNoted(world.getChunkFromBlockCoords(pos), pos) && isNewer(world);
	}

	/** The state of the block at {@code pos} for whoever looks for water: that of a source if there is water in it. */
	public static IBlockState fluidAt(final IBlockAccess access, final BlockPos pos) {
		return fluidAt(world(access), access, pos);
	}

	/** The same for an {@code access} that nobody else has to know, which shows the blocks of {@code world}. */
	public static IBlockState fluidAt(final World world, final IBlockAccess access, final BlockPos pos) {
		IBlockState state = access.getBlockState(pos);
		if (!canHold(state)) {
			return state;
		}
		return isIn(world, access, pos) ? WATER : state;
	}

	/** Whether there is a source of water at {@code pos}, in a block or not. */
	public static boolean isSource(final IBlockAccess access, final BlockPos pos) {
		IBlockState state = fluidAt(access, pos);
		return state.getBlock() instanceof BlockLiquid && state.getBlock().getMaterial() == Material.water && state.getValue(BlockLiquid.LEVEL) == 0;
	}

	/** What a look for liquids hits first in the block at {@code pos}: what it is itself, which is {@code hit}, or the water in it. */
	public static MovingObjectPosition hit(final World world, final BlockPos pos, final Vec3 start, final Vec3 end, final MovingObjectPosition hit) {
		if (!isIn(world, pos)) {
			return hit;
		}
		boolean isBelowWater = fluidAt(world, pos.up()).getBlock().getMaterial() == Material.water;
		double top = pos.getY() + (isBelowWater ? 1.0 : SURFACE);
		AxisAlignedBB water = new AxisAlignedBB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0, top, pos.getZ() + 1.0);
		MovingObjectPosition atWater = water.calculateIntercept(start, end);
		if (atWater == null || hit != null && start.squareDistanceTo(hit.hitVec) <= start.squareDistanceTo(atWater.hitVec)) {
			return hit;
		}
		return new MovingObjectPosition(atWater.hitVec, atWater.sideHit, pos);
	}

	/** The world that vanilla's ways to look at blocks show, or null. */
	private static World world(final IBlockAccess access) {
		if (access instanceof World) {
			return (World) access;
		}
		return access instanceof ChunkCache ? ((ChunkCacheAccessor) access).version$world() : null;
	}

	/** Lets a player put a block at {@code pos}, where it keeps the water if it takes the place of a source. */
	public static boolean place(final World world, final BlockPos pos, final IBlockState state, final int flags) {
		boolean isInSource = canHold(state) && isNewer(world) && isSource(world, pos);
		boolean isPlaced = world.setBlockState(pos, state, flags);
		if (isPlaced && isInSource) {
			add(world, pos);
		}
		return isPlaced;
	}

	/** Pours water into the block at {@code pos}, which has to be one it fits into. */
	public static void add(final World world, final BlockPos pos) {
		if (world.isRemote && !VersionMod.proxy.isServers(Features.WATERLOGGING, GameVersion.V26_4_1)) {
			// Nobody would ever tell the client that it is wrong.
			return;
		}
		change(world, pos, true);
	}

	public static void remove(final World world, final BlockPos pos) {
		change(world, pos, false);
	}

	private static void change(final World world, final BlockPos pos, final boolean isWet) {
		Chunk chunk = world.getChunkFromBlockCoords(pos);
		if (isNoted(chunk, pos) == isWet) {
			return;
		}
		note(chunk, pos, isWet);
		if (world.isRemote) {
			world.markBlockRangeForRenderUpdate(pos, pos);
		} else {
			WaterEvents.onChanged(world, pos);
			world.notifyNeighborsOfStateChange(pos, Blocks.flowing_water);
			WaterTicks.schedule(world, pos);
		}
	}

	/** Called when the state of the block at {@code pos} has changed. Another block does not keep the water. */
	public static void onBlockChanged(final World world, final Chunk chunk, final BlockPos pos, final boolean isOtherBlock) {
		if (!isNoted(chunk, pos)) {
			return;
		}
		if (isOtherBlock || !canHold(chunk.getBlockState(pos))) {
			note(chunk, pos, false);
			if (!world.isRemote) {
				WaterEvents.onChanged(world, pos);
			}
		} else if (!world.isRemote) {
			WaterTicks.schedule(world, pos);
		}
	}

	/** Whether the chunk has kept water at {@code pos}, with either version. */
	public static boolean isNoted(final Chunk chunk, final BlockPos pos) {
		int[] places = ((WateredChunk) chunk).version$water();
		return places.length > 0 && Arrays.binarySearch(places, ChunkPlaces.index(pos)) >= 0;
	}

	/** Changes only what the chunk keeps. */
	public static void note(final Chunk chunk, final BlockPos pos, final boolean isWet) {
		WateredChunk watered = (WateredChunk) chunk;
		int[] places = watered.version$water();
		int index = ChunkPlaces.index(pos);
		int at = Arrays.binarySearch(places, index);
		if (at >= 0 == isWet) {
			return;
		}
		int[] changed;
		if (isWet) {
			changed = Arrays.copyOf(places, places.length + 1);
			System.arraycopy(places, -at - 1, changed, -at, places.length + at + 1);
			changed[-at - 1] = index;
		} else {
			changed = places.length == 1 ? NOWHERE : Arrays.copyOf(places, places.length - 1);
			System.arraycopy(places, at + 1, changed, at, places.length - at - 1);
		}
		watered.version$setWater(changed);
		chunk.setChunkModified();
	}
}
