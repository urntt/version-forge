package com.urntt.version.client.movement;

import com.urntt.version.enchantment.SoulSpeed;
import com.urntt.version.feature.Features;
import com.urntt.version.water.Waterlogging;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;

/**
 * 26.4.1's rule for {@link Features#SOUL_SAND} ({@code Entity.getBlockSpeedFactor}): the block the feet are in slows the
 * player, or else the one that holds them up, once per movement.
 */
public final class SoulSand {
	/** What is left of the horizontal speed, in all versions. */
	private static final double FACTOR = 0.4;

	private SoulSand() {
	}

	public static void slow(final EntityPlayerSP player, final SupportingBlock supportingBlock) {
		if (player.noClip || player.capabilities.isFlying || SoulSpeed.level(player) > 0) {
			return;
		}
		Block feet = block(player, new BlockPos(player.posX, player.posY, player.posZ));
		if (feet == Blocks.soul_sand
				|| Waterlogging.fluidAt(player.worldObj, new BlockPos(player.posX, player.posY, player.posZ)).getBlock().getMaterial() != Material.water && block(player, supportingBlock.affecting(player)) == Blocks.soul_sand) {
			player.motionX *= FACTOR;
			player.motionZ *= FACTOR;
		}
	}

	private static Block block(final EntityPlayerSP player, final BlockPos pos) {
		return player.worldObj.getBlockState(pos).getBlock();
	}
}
