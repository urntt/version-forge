package com.urntt.version.client.movement;

import com.urntt.version.feature.Features;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

/** 26.4.1's rule for {@link Features#SPRINT_WALLS} ({@code LocalPlayer.isHorizontalCollisionMinor}). */
public final class WallCollision {
	/** The largest angle between the input and the movement of a player who only brushes a wall: 8 degrees. */
	private static final double MINOR_ANGLE = 0.13962634F;
	private static final double MIN_LENGTH_SQUARED = 1.0E-5F;
	private static final float RADIANS = (float) (Math.PI / 180.0);

	private WallCollision() {
	}

	/** Whether a wall only turned {@code player} a little aside, who still moved by {@code x} and {@code z}. */
	public static boolean isMinor(final EntityLivingBase player, final double x, final double z) {
		float yaw = player.rotationYaw * RADIANS;
		double sin = MathHelper.sin(yaw);
		double cos = MathHelper.cos(yaw);
		double wantedX = player.moveStrafing * cos - player.moveForward * sin;
		double wantedZ = player.moveForward * cos + player.moveStrafing * sin;
		double wantedSquared = wantedX * wantedX + wantedZ * wantedZ;
		double movedSquared = x * x + z * z;
		if (wantedSquared < MIN_LENGTH_SQUARED || movedSquared < MIN_LENGTH_SQUARED) {
			return false;
		}
		return Math.acos((wantedX * x + wantedZ * z) / Math.sqrt(wantedSquared * movedSquared)) < MINOR_ANGLE;
	}
}
