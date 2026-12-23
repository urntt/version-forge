package com.urntt.version.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * 26.4.1's rule for {@link Features#BLOCK_PATH} ({@code Entity.applyEffectsFromBlocks}, {@code
 * ServerPlayer.fallDamageResettingHack}): every block along a player's movement acts on them, one axis after the other as they
 * moved, and a ladder or vine the feet pass through ends a fall. In 1.8.9 only the blocks they are in afterwards do.
 */
public final class BlockPath {
	/** How far a player has to be in a block to touch it. */
	private static final double MARGIN = 0.001;

	private final Entity player;
	private final AxisAlignedBB start;
	private final AxisAlignedBB end;
	private final boolean southFirst;

	/**
	 * @param start the player's box before the movement
	 * @param x how far the player wanted to move to the east
	 * @param z how far the player wanted to move to the south
	 */
	public BlockPath(final Entity player, final AxisAlignedBB start, final double x, final double z) {
		this.player = player;
		this.start = start;
		this.end = player.getEntityBoundingBox();
		this.southFirst = VersionRules.version(Features.COLLISION_ORDER, player) == GameVersion.V26_4_1 && Math.abs(x) < Math.abs(z);
	}

	public static boolean applies(final Entity entity) {
		return entity instanceof EntityPlayer && VersionRules.version(Features.BLOCK_PATH, entity) == GameVersion.V26_4_1;
	}

	/** Lets the blocks act on the player. */
	public void touch() {
		World world = this.player.worldObj;
		Set<BlockPos> atEnd = blocks(this.end);
		Set<BlockPos> path = this.blocks();
		path.addAll(atEnd);
		if (!isLoaded(world, path)) {
			return;
		}
		Vec3 from = feet(this.start);
		Vec3 to = feet(this.end);
		for (BlockPos pos : path) {
			// A portal takes the player out of this world, and a cactus can kill them.
			if (this.player.worldObj != world || !this.player.isEntityAlive()) {
				return;
			}
			IBlockState state = world.getBlockState(pos);
			Block block = state.getBlock();
			// Soul sand has its own feature, by which it matters where the player is afterwards.
			if (block != Blocks.soul_sand || atEnd.contains(pos)) {
				block.onEntityCollidedWithBlock(world, pos, state, this.player);
			}
			if ((block == Blocks.ladder || block == Blocks.vine) && passes(from, to, pos)) {
				this.player.fallDistance = 0.0F;
			}
		}
	}

	private static boolean isLoaded(final World world, final Set<BlockPos> path) {
		for (BlockPos pos : path) {
			if (!world.isBlockLoaded(pos)) {
				return false;
			}
		}
		return true;
	}

	/** The blocks the player's box passes through on the way, up or down first. */
	private Set<BlockPos> blocks() {
		double x = this.end.minX - this.start.minX;
		double y = this.end.minY - this.start.minY;
		double z = this.end.minZ - this.start.minZ;
		Set<BlockPos> blocks = blocks(this.start.addCoord(0.0, y, 0.0));
		AxisAlignedBB box = this.start.offset(0.0, y, 0.0);
		if (this.southFirst) {
			blocks.addAll(blocks(box.addCoord(0.0, 0.0, z)));
			blocks.addAll(blocks(box.offset(0.0, 0.0, z).addCoord(x, 0.0, 0.0)));
		} else {
			blocks.addAll(blocks(box.addCoord(x, 0.0, 0.0)));
			blocks.addAll(blocks(box.offset(x, 0.0, 0.0).addCoord(0.0, 0.0, z)));
		}
		return blocks;
	}

	private static Set<BlockPos> blocks(final AxisAlignedBB box) {
		Set<BlockPos> blocks = new LinkedHashSet<>();
		for (BlockPos pos : BlockPos.getAllInBox(new BlockPos(box.minX + MARGIN, box.minY + MARGIN, box.minZ + MARGIN),
				new BlockPos(box.maxX - MARGIN, box.maxY - MARGIN, box.maxZ - MARGIN))) {
			blocks.add(pos);
		}
		return blocks;
	}

	private static Vec3 feet(final AxisAlignedBB box) {
		return new Vec3((box.minX + box.maxX) / 2.0, box.minY, (box.minZ + box.maxZ) / 2.0);
	}

	private static boolean passes(final Vec3 from, final Vec3 to, final BlockPos pos) {
		AxisAlignedBB block = new AxisAlignedBB(pos, pos.add(1, 1, 1));
		return block.isVecInside(from) || block.calculateIntercept(from, to) != null;
	}
}
