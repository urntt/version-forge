package com.urntt.version.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;

/**
 * 26.4.1's currents ({@code EntityFluidInteraction.applyCurrentsTo}), which push a player once at the start of each tick:
 * {@link Features#WATER_CURRENT} and {@link Features#LAVA_CURRENT}.
 */
public final class FluidCurrents {
	private static final double LAVA_PUSH = 0.0023333333333333335;
	/** Where water evaporates, lava flows as fast as water. */
	private static final double NETHER_LAVA_PUSH = 0.007;
	/** The speed that {@link Features#VELOCITY_CUTOFF} takes for resting, so that a weaker push would never move the player. */
	private static final double RESTING_SPEED = 0.003;
	private static final double RESTING_SPEED_1_8_9 = 0.005;
	/** How much stronger than that a push is made. */
	private static final double WEAKEST_PUSH = 1.5;
	private static final double NO_PUSH = 1.0E-5F;

	private FluidCurrents() {
	}

	public static void push(final EntityPlayer player) {
		boolean water = isNewer(Features.WATER_CURRENT, player);
		boolean lava = isNewer(Features.LAVA_CURRENT, player);
		if (!water && !lava || !player.isPushedByWater()) {
			return;
		}
		Vec3 push = new Vec3(0.0, 0.0, 0.0);
		if (water) {
			push = push.add(FluidContact.of(player, Material.water).averagePush());
		}
		if (lava) {
			double strength = player.worldObj.provider.doesWaterVaporize() ? NETHER_LAVA_PUSH : LAVA_PUSH;
			push = push.add(FluidContact.of(player, Material.lava).averagePush(strength));
		}
		double length = push.lengthVector();
		double x = player.motionX + push.xCoord;
		double z = player.motionZ + push.zCoord;
		double resting = isNewer(Features.VELOCITY_CUTOFF, player) ? RESTING_SPEED : RESTING_SPEED_1_8_9;
		double weakest = resting * WEAKEST_PUSH;
		double factor = x * x + z * z < resting * resting && length > NO_PUSH && length < weakest ? weakest / length : 1.0;
		player.motionX += push.xCoord * factor;
		player.motionY += push.yCoord * factor;
		player.motionZ += push.zCoord * factor;
	}

	private static boolean isNewer(final Feature feature, final EntityPlayer player) {
		return VersionRules.version(feature, player) == GameVersion.V26_4_1;
	}
}
