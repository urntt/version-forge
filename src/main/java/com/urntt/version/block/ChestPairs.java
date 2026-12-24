package com.urntt.version.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * {@link Features#CHEST_PAIRS}: which chests make up a large one. 1.8.9 looks which chests are next to each other. In 26.4.1
 * ({@code ChestBlock}) each chest knows, which is noted here in what the world saves of it. Chests without a note, such as the
 * ones of the world's generation and of 1.8.9, go together as before.
 */
public final class ChestPairs {
	/** Together with another chest without a note, if one is next to it. */
	public static final int UNKNOWN = -2;
	public static final int SINGLE = -1;
	/** Changes a block and tells the neighbors and clients. */
	private static final int WITH_NEIGHBORS = 3;

	/** Between the two calls that a block gets while a player places it. */
	private static final ThreadLocal<Placing> PLACING = new ThreadLocal<>();

	private ChestPairs() {
	}

	public static boolean isNewer(final World world) {
		return VersionRules.version(Features.CHEST_PAIRS, world) == GameVersion.V26_4_1;
	}

	/** Where the other half of the large chest at {@code pos} is, or null. */
	public static EnumFacing partner(final IBlockAccess world, final BlockPos pos) {
		EnumFacing partner = candidate(world, pos);
		// Of three in a row without a note, only two go together.
		return partner != null && candidate(world, pos.offset(partner)) == partner.getOpposite() ? partner : null;
	}

	/** Where the first chest is that fits the one at {@code pos}, or null. */
	private static EnumFacing candidate(final IBlockAccess world, final BlockPos pos) {
		Block chest = world.getBlockState(pos).getBlock();
		if (!(chest instanceof BlockChest)) {
			return null;
		}
		int own = note(world, pos);
		if (own == SINGLE) {
			return null;
		}
		for (EnumFacing side : EnumFacing.HORIZONTALS) {
			if (own == UNKNOWN || own == side.getHorizontalIndex()) {
				BlockPos beside = pos.offset(side);
				if (world.getBlockState(beside).getBlock() == chest) {
					int other = note(world, beside);
					if (other == UNKNOWN || other == side.getOpposite().getHorizontalIndex()) {
						return side;
					}
				}
			}
		}
		return null;
	}

	/** What is noted in the chest at {@code pos}. */
	public static int note(final IBlockAccess world, final BlockPos pos) {
		TileEntity entity = world.getTileEntity(pos);
		return entity instanceof PairedChest ? ((PairedChest) entity).version$partner() : UNKNOWN;
	}

	/** Notes in the chest at {@code pos} which one it goes with, and lets it and the chests around look again. */
	public static void note(final World world, final BlockPos pos, final int partner) {
		TileEntity entity = world.getTileEntity(pos);
		if (entity instanceof PairedChest && ((PairedChest) entity).version$partner() != partner) {
			((PairedChest) entity).version$setPartner(partner);
			entity.markDirty();
			if (!world.isRemote) {
				ChestPairEvents.onChanged(world, pos);
			}
			entity.updateContainingBlockInfo();
			for (EnumFacing side : EnumFacing.HORIZONTALS) {
				TileEntity beside = world.getTileEntity(pos.offset(side));
				if (beside instanceof TileEntityChest) {
					beside.updateContainingBlockInfo();
				}
			}
		}
	}

	/** What the chest at {@code pos} finds at {@code beside}: only its other half is a chest for it. */
	public static IBlockState seen(final IBlockAccess world, final BlockPos beside, final BlockPos pos, final Block chest) {
		IBlockState state = world.getBlockState(beside);
		if (state.getBlock() != chest || !isNextTo(pos, beside)) {
			return state;
		}
		EnumFacing partner = partner(world, pos);
		return partner != null && pos.offset(partner).equals(beside) ? state : Blocks.air.getDefaultState();
	}

	private static boolean isNextTo(final BlockPos pos, final BlockPos other) {
		return pos.getY() == other.getY() && Math.abs(pos.getX() - other.getX()) + Math.abs(pos.getZ() - other.getZ()) == 1;
	}

	/** A player is about to put a chest at {@code pos}. */
	public static void startPlacing(final World world, final BlockPos pos, final EnumFacing clicked) {
		PLACING.set(new Placing(world, pos, clicked));
	}

	/** Whether a player is about to put a chest at {@code pos}, which decides itself what it goes with. */
	public static boolean isPlacing(final World world, final BlockPos pos) {
		Placing placing = PLACING.get();
		return placing != null && placing.world == world && placing.pos.equals(pos);
	}

	/** {@code ChestBlock.getStateForPlacement}. */
	public static void place(final World world, final BlockPos pos, final IBlockState state, final EntityLivingBase placer, final ItemStack stack) {
		EnumFacing clicked = isPlacing(world, pos) ? PLACING.get().clicked : EnumFacing.UP;
		PLACING.remove();
		// So that chests without a note do not take this one for theirs.
		note(world, pos, SINGLE);
		Block chest = state.getBlock();
		EnumFacing facing = placer.getHorizontalFacing().getOpposite();
		EnumFacing partner = null;
		if (placer.isSneaking()) {
			EnumFacing other = clicked.getAxis().isHorizontal() ? facingOfSingle(world, pos.offset(clicked.getOpposite()), chest) : null;
			if (other != null && other.getAxis() != clicked.getAxis()) {
				facing = other;
				partner = clicked.getOpposite();
			}
		} else if (facingOfSingle(world, pos.offset(facing.rotateY()), chest) == facing) {
			partner = facing.rotateY();
		} else if (facingOfSingle(world, pos.offset(facing.rotateYCCW()), chest) == facing) {
			partner = facing.rotateYCCW();
		}
		world.setBlockState(pos, state.withProperty(BlockChest.FACING, facing), WITH_NEIGHBORS);
		if (partner != null) {
			note(world, pos.offset(partner), partner.getOpposite().getHorizontalIndex());
			note(world, pos, partner.getHorizontalIndex());
		}
		if (stack.hasDisplayName() && world.getTileEntity(pos) instanceof TileEntityChest) {
			((TileEntityChest) world.getTileEntity(pos)).setCustomName(stack.getDisplayName());
		}
	}

	/** Where a chest at {@code pos} looks that could become half of a large one, or null. */
	private static EnumFacing facingOfSingle(final World world, final BlockPos pos, final Block chest) {
		IBlockState state = world.getBlockState(pos);
		return state.getBlock() == chest && partner(world, pos) == null ? state.getValue(BlockChest.FACING) : null;
	}

	private static final class Placing {
		private final World world;
		private final BlockPos pos;
		private final EnumFacing clicked;

		private Placing(final World world, final BlockPos pos, final EnumFacing clicked) {
			this.world = world;
			this.pos = pos;
			this.clicked = clicked;
		}
	}
}
