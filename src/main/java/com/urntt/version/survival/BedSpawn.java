package com.urntt.version.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.text.ServerTexts;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/** {@link Features#BED_SPAWN}: a player who wants to sleep respawns there from then on ({@code ServerPlayer.startSleepInBed}). */
public final class BedSpawn {
	private static final double MAX_SIDEWAYS = 3.0;
	private static final double MAX_UPWARDS = 2.0;

	private BedSpawn() {
	}

	/** @param head the head of the bed that {@code player} clicked, which nobody sleeps in */
	public static void set(final EntityPlayer player, final BlockPos head) {
		World world = player.worldObj;
		Block bed = world.getBlockState(head).getBlock();
		if (world.isRemote || VersionRules.server(Features.BED_SPAWN) != GameVersion.V26_4_1 || player.isPlayerSleeping()
				|| !player.isEntityAlive() || !world.provider.isSurfaceWorld() || !bed.isBed(world, head, player)) {
			return;
		}
		EnumFacing toFoot = bed.getBedDirection(world, head).getOpposite();
		BlockPos foot = head.offset(toFoot);
		if (!isNear(player, head) && !isNear(player, foot) || !isFree(world, head.up()) || !isFree(world, foot.up())) {
			return;
		}
		boolean isNew = !head.equals(player.getBedLocation(player.dimension));
		player.setSpawnPoint(head, false);
		if (isNew && head.equals(player.getBedLocation(player.dimension))) {
			player.addChatMessage(ServerTexts.translatable(player, ServerTexts.SPAWN_SET));
		}
	}

	private static boolean isNear(final EntityPlayer player, final BlockPos part) {
		return Math.abs(player.posX - (part.getX() + 0.5)) <= MAX_SIDEWAYS && Math.abs(player.posY - part.getY()) <= MAX_UPWARDS
				&& Math.abs(player.posZ - (part.getZ() + 0.5)) <= MAX_SIDEWAYS;
	}

	private static boolean isFree(final World world, final BlockPos pos) {
		return !world.getBlockState(pos).getBlock().isNormalCube();
	}
}
