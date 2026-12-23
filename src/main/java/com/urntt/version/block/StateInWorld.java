package com.urntt.version.block;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;

/** A world in which one block has another state. It knows nothing of light and biomes, which no box depends on. */
final class StateInWorld implements IBlockAccess {
	private final World world;
	private final BlockPos pos;
	private final IBlockState state;

	StateInWorld(final World world, final BlockPos pos, final IBlockState state) {
		this.world = world;
		this.pos = pos;
		this.state = state;
	}

	@Override
	public IBlockState getBlockState(final BlockPos asked) {
		return asked.equals(this.pos) ? this.state : this.world.getBlockState(asked);
	}

	@Override
	public TileEntity getTileEntity(final BlockPos asked) {
		return this.world.getTileEntity(asked);
	}

	@Override
	public boolean isAirBlock(final BlockPos asked) {
		return this.getBlockState(asked).getBlock().isAir(this, asked);
	}

	@Override
	public int getStrongPower(final BlockPos asked, final EnumFacing direction) {
		return this.world.getStrongPower(asked, direction);
	}

	@Override
	public boolean isSideSolid(final BlockPos asked, final EnumFacing side, final boolean fallback) {
		return asked.equals(this.pos) ? this.state.getBlock().isSideSolid(this, asked, side) : this.world.isSideSolid(asked, side, fallback);
	}

	@Override
	public int getCombinedLight(final BlockPos asked, final int least) {
		return least;
	}

	@Override
	public BiomeGenBase getBiomeGenForCoords(final BlockPos asked) {
		return BiomeGenBase.plains;
	}

	@Override
	public boolean extendedLevelsInChunkCache() {
		return false;
	}

	@Override
	public WorldType getWorldType() {
		return this.world.getWorldType();
	}
}
