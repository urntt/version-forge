package com.urntt.version.client.water;

import com.urntt.version.network.WaterPayload;
import com.urntt.version.water.ChunkPlaces;
import com.urntt.version.water.WateredChunk;
import com.urntt.version.water.Waterlogging;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;

/** The world as water is drawn in it, for {@link Waterlogging}: blocks with water in them are water. */
public final class WaterView implements IBlockAccess {
	private static final int SECTION = 16;

	private static World world;
	private static boolean isDrawn;

	private final World seen;
	private final IBlockAccess blocks;

	/** Shows the blocks of {@code seen} as {@code blocks} does, which may be another mod's. OptiFine draws chunks with one of its own. */
	public WaterView(final World seen, final IBlockAccess blocks) {
		this.seen = seen;
		this.blocks = blocks;
	}

	/** Called after each tick in {@code current}, which is {@code null} without a world: draws it again when the feature changes. */
	public static void tick(final World current) {
		boolean isNewer = current != null && Waterlogging.isNewer(current);
		if (current == world && isNewer != isDrawn) {
			Minecraft.getMinecraft().renderGlobal.loadRenderers();
		}
		world = current;
		isDrawn = isNewer;
	}

	/** Called when the server tells about blocks with water. */
	public static void onTold(final WaterPayload told) {
		World world = Minecraft.getMinecraft().theWorld;
		if (world != null) {
			told.places().forEach((pos, isWet) -> {
				Waterlogging.note(world.getChunkFromBlockCoords(pos), pos, isWet);
				world.markBlockRangeForRenderUpdate(pos, pos);
			});
		}
	}

	/** {@code blocks}, or this view of them if there are blocks with water around {@code pos}. */
	public static IBlockAccess around(final IBlockAccess blocks, final BlockPos pos) {
		World world = Minecraft.getMinecraft().theWorld;
		if (blocks instanceof WaterView || world == null) {
			return blocks;
		}
		for (int chunkX = pos.getX() - 1 >> 4; chunkX <= pos.getX() + 1 >> 4; chunkX++) {
			for (int chunkZ = pos.getZ() - 1 >> 4; chunkZ <= pos.getZ() + 1 >> 4; chunkZ++) {
				if (((WateredChunk) world.getChunkFromChunkCoords(chunkX, chunkZ)).version$water().length > 0) {
					return new WaterView(world, blocks);
				}
			}
		}
		return blocks;
	}

	/** The blocks with water in the cube of a chunk that starts at {@code from}. */
	public static List<BlockPos> inSection(final World world, final BlockPos from) {
		List<BlockPos> places = new ArrayList<>();
		Chunk chunk = world.getChunkFromBlockCoords(from);
		for (int index : ((WateredChunk) chunk).version$water()) {
			BlockPos pos = ChunkPlaces.position(chunk.xPosition, chunk.zPosition, index);
			if (pos.getY() >= from.getY() && pos.getY() < from.getY() + SECTION && Waterlogging.isIn(world, pos)) {
				places.add(pos);
			}
		}
		return places;
	}

	/** Whether the block that has the water covers it at the bottom. */
	public boolean isCoveredBelow(final BlockPos pos) {
		IBlockState state = this.blocks.getBlockState(pos);
		return state.getBlock() instanceof BlockSlab && state.getValue(BlockSlab.HALF) == BlockSlab.EnumBlockHalf.BOTTOM
				|| state.getBlock() instanceof BlockStairs && state.getValue(BlockStairs.HALF) == BlockStairs.EnumHalf.BOTTOM;
	}

	@Override
	public IBlockState getBlockState(final BlockPos pos) {
		return Waterlogging.fluidAt(this.seen, this.blocks, pos);
	}

	@Override
	public TileEntity getTileEntity(final BlockPos pos) {
		return this.blocks.getTileEntity(pos);
	}

	@Override
	public int getCombinedLight(final BlockPos pos, final int lightValue) {
		return this.blocks.getCombinedLight(pos, lightValue);
	}

	@Override
	public boolean isAirBlock(final BlockPos pos) {
		return this.blocks.isAirBlock(pos);
	}

	@Override
	public BiomeGenBase getBiomeGenForCoords(final BlockPos pos) {
		return this.blocks.getBiomeGenForCoords(pos);
	}

	@Override
	public boolean extendedLevelsInChunkCache() {
		return this.blocks.extendedLevelsInChunkCache();
	}

	@Override
	public int getStrongPower(final BlockPos pos, final EnumFacing direction) {
		return this.blocks.getStrongPower(pos, direction);
	}

	@Override
	public WorldType getWorldType() {
		return this.blocks.getWorldType();
	}

	@Override
	public boolean isSideSolid(final BlockPos pos, final EnumFacing side, final boolean fallback) {
		return this.blocks.isSideSolid(pos, side, fallback);
	}
}
