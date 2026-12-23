package com.urntt.version.movement;

import com.urntt.version.feature.Features;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;

/**
 * 26.4.1's rule for {@link Features#SNEAK_EDGE} ({@code Player.maybeBackOffFromEdge}). How the movement towards an edge gets
 * shorter is the same in both versions; what differs is when, and what counts as an edge.
 */
public final class SneakEdge {
	/** How much narrower than the player, and how much deeper than a step, the space without ground is. */
	private static final double MARGIN = 1.0E-7;

	private SneakEdge() {
	}

	/**
	 * Whether sneaking holds {@code player} on edges in a movement by {@code y} upwards: while they stand, and after they
	 * left the ground until they are lower than a step.
	 */
	public static boolean holds(final EntityPlayer player, final double y) {
		return !player.capabilities.isFlying && y <= 0.0 && (player.onGround || player.fallDistance < player.stepHeight
				&& !ground(player, 0.0, 0.0, player.stepHeight - player.fallDistance).isEmpty());
	}

	/** The boxes at most {@code depth} below the feet of {@code player}, moved by {@code x} and {@code z}. */
	public static List<AxisAlignedBB> ground(final EntityPlayer player, final double x, final double z, final double depth) {
		AxisAlignedBB box = player.getEntityBoundingBox();
		return player.worldObj.getCollidingBoundingBoxes(player, new AxisAlignedBB(box.minX + MARGIN + x, box.minY - depth - MARGIN,
				box.minZ + MARGIN + z, box.maxX - MARGIN + x, box.minY, box.maxZ - MARGIN + z));
	}
}
