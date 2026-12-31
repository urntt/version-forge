package com.urntt.version.projectile;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.combat.PlayerConnectionAccessor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.Vec3;

/**
 * {@link Features#SHOOTER_MOTION}: what a player throws or shoots starts with their own speed on top ({@code
 * Projectile.shootFromRotation}).
 */
public final class ShooterMotion {
	private static final Vec3 NONE = new Vec3(0.0, 0.0, 0.0);

	private ShooterMotion() {
	}

	/** Gives {@code projectile}, which {@code shooter} has just let go of, their speed. */
	public static void addTo(final Entity projectile, final Entity shooter) {
		if (!(shooter instanceof EntityPlayerMP) || VersionRules.server(Features.SHOOTER_MOTION) != GameVersion.V26_4_1) {
			return;
		}
		Vec3 motion = of((EntityPlayerMP) shooter);
		projectile.motionX += motion.xCoord;
		// On the ground, only the horizontal speed counts.
		projectile.motionY += shooter.onGround ? 0.0 : motion.yCoord;
		projectile.motionZ += motion.zCoord;
	}

	/** How far {@code player} got with their last movement packet, or what they ride in its last tick. */
	private static Vec3 of(final EntityPlayerMP player) {
		Entity vehicle = player.ridingEntity;
		if (vehicle != null) {
			return new Vec3(vehicle.posX - vehicle.prevPosX, vehicle.posY - vehicle.prevPosY, vehicle.posZ - vehicle.prevPosZ);
		}
		if (player.playerNetServerHandler == null) {
			// A mod's fake player, which does not move by itself.
			return NONE;
		}
		PlayerConnectionAccessor connection = (PlayerConnectionAccessor) player.playerNetServerHandler;
		return new Vec3(player.posX - connection.version$lastX(), player.posY - connection.version$lastY(), player.posZ - connection.version$lastZ());
	}
}
