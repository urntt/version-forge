package com.urntt.version.enchantment;

import com.urntt.version.feature.Features;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * Frost Walker of {@link Features#WALKER_ENCHANTS}: whoever walks to another block or lands turns the water around the block
 * they stand on into ice, which {@link FrostedIce} melts again.
 */
public final class FrostWalker {
	private static final int BASE_RADIUS = 2;
	/** The slot of the boots, after the held item. */
	public static final int BOOTS = 1;

	private FrostWalker() {
	}

	/** Called on the server when {@code walker} is in another block than before or lands. */
	public static void freeze(final EntityLivingBase walker) {
		World world = walker.worldObj;
		int level = NewerEnchantment.FROST_WALKER.level(walker.getEquipmentInSlot(BOOTS), world);
		if (level == 0 || !walker.onGround || walker.isRiding()
				|| !(walker instanceof EntityPlayer) && !world.getGameRules().getBoolean("mobGriefing")) {
			return;
		}
		int radius = BASE_RADIUS + level;
		BlockPos center = new BlockPos(walker).down();
		for (BlockPos pos : BlockPos.getAllInBox(center.add(-radius, 0, -radius), center.add(radius, 0, radius))) {
			double x = pos.getX() + 0.5 - walker.posX;
			double z = pos.getZ() + 0.5 - walker.posZ;
			if (x * x + z * z < radius * radius && world.isAirBlock(pos.up()) && isStillWater(world.getBlockState(pos))
					&& world.checkNoEntityCollision(Blocks.ice.getCollisionBoundingBox(world, pos, Blocks.ice.getDefaultState()))) {
				FrostedIce.of((WorldServer) world).place(pos);
			}
		}
	}

	private static boolean isStillWater(final IBlockState state) {
		Block block = state.getBlock();
		return (block == Blocks.water || block == Blocks.flowing_water) && state.getValue(BlockLiquid.LEVEL) == 0;
	}
}
