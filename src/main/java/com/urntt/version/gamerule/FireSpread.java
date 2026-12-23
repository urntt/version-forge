package com.urntt.version.gamerule;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** Whether fire may spread at a place, for {@link NewerGameRule#FIRE_SPREAD_RADIUS_AROUND_PLAYER}. */
public final class FireSpread {
	private FireSpread() {
	}

	public static boolean isAllowed(final World world, final BlockPos pos) {
		int radius = NewerGameRule.FIRE_SPREAD_RADIUS_AROUND_PLAYER.number(world);
		if (radius == NewerGameRule.EVERYWHERE) {
			return true;
		}
		for (EntityPlayer player : world.playerEntities) {
			if (!player.isSpectator() && player.getDistanceSq(pos.getX(), pos.getY(), pos.getZ()) < (double) radius * radius) {
				return true;
			}
		}
		return false;
	}
}
