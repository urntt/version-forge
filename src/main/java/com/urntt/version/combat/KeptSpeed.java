package com.urntt.version.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.combat.NetworkSystemAccessor;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;

/**
 * {@link Features#KNOCKBACK} between players as in 1.7.10: the server keeps the speed of a hit, so that the next one adds
 * to it, and tells the client of it at the end of its tick. 1.8.9 tells of it at once and restores the speed from before.
 */
public final class KeptSpeed {
	private static final double GRAVITY = 0.08;
	private static final double VERTICAL_DRAG = 0.98F;
	private static final double AIR_FRICTION = 0.91F;
	private static final double WATER_DRAG = 0.8F;
	private static final double LAVA_DRAG = 0.5;
	private static final double FLUID_SINKING = 0.02;

	/** What the mod keeps for each player on the server. */
	public interface Holder {
		/** The speed to tell of at the end of the tick, or {@code null} for the one the player has then. */
		Vec3 version$speedToSend();

		void version$setSpeedToSend(Vec3 speed);
	}

	private KeptSpeed() {
	}

	/** Whether the speed of {@code target}, whom {@code attacker} just hit, is kept, which this remembers then. */
	public static boolean keep(final EntityPlayer attacker, final EntityPlayerMP target) {
		if (VersionRules.server(Features.KNOCKBACK) != GameVersion.V1_7_10) {
			return false;
		}
		Vec3 speed = new Vec3(target.motionX, target.motionY, target.motionZ);
		((Holder) target).version$setSpeedToSend(joinedBefore(attacker, target) ? afterTick(target, speed) : speed);
		return true;
	}

	/** The packet that tells clients of the speed of {@code entity}. */
	public static S12PacketEntityVelocity packet(final Entity entity, final S12PacketEntityVelocity vanilla) {
		if (!(entity instanceof EntityPlayerMP)) {
			return vanilla;
		}
		Vec3 speed = ((Holder) entity).version$speedToSend();
		((Holder) entity).version$setSpeedToSend(null);
		return speed == null ? vanilla : new S12PacketEntityVelocity(entity.getEntityId(), speed.xCoord, speed.yCoord, speed.zCoord);
	}

	/**
	 * 1.7.10 handled the packets of one connection after the other, in the order in which they had joined. So if the
	 * attacker had joined before the target, the target's own packet of the same tick moved the speed on before clients
	 * were told. 1.8.9 handles packets as they arrive, so the order comes from the connections instead of from chance.
	 */
	private static boolean joinedBefore(final EntityPlayer attacker, final EntityPlayerMP target) {
		if (!(attacker instanceof EntityPlayerMP) || ((EntityPlayerMP) attacker).playerNetServerHandler == null) {
			return false;
		}
		List<NetworkManager> connections =
				((NetworkSystemAccessor) target.mcServer.getNetworkSystem()).version$connections();
		synchronized (connections) {
			for (NetworkManager connection : connections) {
				if (connection.getNetHandler() == ((EntityPlayerMP) attacker).playerNetServerHandler) {
					return true;
				}
				if (connection.getNetHandler() == target.playerNetServerHandler) {
					return false;
				}
			}
		}
		return false;
	}

	/** What a tick without input leaves of {@code speed}. */
	private static Vec3 afterTick(final EntityPlayerMP player, final Vec3 speed) {
		Vec3 moved = collide(player, speed);
		double x = moved.xCoord == speed.xCoord ? speed.xCoord : 0.0;
		double y = moved.yCoord == speed.yCoord ? speed.yCoord : 0.0;
		double z = moved.zCoord == speed.zCoord ? speed.zCoord : 0.0;
		if (player.isInWater() || player.isInLava()) {
			double drag = player.isInWater() ? WATER_DRAG : LAVA_DRAG;
			return new Vec3(x * drag, y * drag - FLUID_SINKING, z * drag);
		}
		double friction = AIR_FRICTION * (player.onGround ? slipperiness(player) : 1.0);
		return new Vec3(x * friction, (y - GRAVITY) * VERTICAL_DRAG, z * friction);
	}

	/** How far {@code player} gets, in the order of the axes in which players collide. */
	private static Vec3 collide(final EntityPlayerMP player, final Vec3 speed) {
		AxisAlignedBB box = player.getEntityBoundingBox();
		List<AxisAlignedBB> obstacles =
				player.worldObj.getCollidingBoundingBoxes(player, box.addCoord(speed.xCoord, speed.yCoord, speed.zCoord));
		double y = speed.yCoord;
		for (AxisAlignedBB obstacle : obstacles) {
			y = obstacle.calculateYOffset(box, y);
		}
		box = box.offset(0.0, y, 0.0);
		double x = speed.xCoord;
		for (AxisAlignedBB obstacle : obstacles) {
			x = obstacle.calculateXOffset(box, x);
		}
		box = box.offset(x, 0.0, 0.0);
		double z = speed.zCoord;
		for (AxisAlignedBB obstacle : obstacles) {
			z = obstacle.calculateZOffset(box, z);
		}
		return new Vec3(x, y, z);
	}

	private static double slipperiness(final EntityPlayerMP player) {
		BlockPos below = new BlockPos(player.posX, Math.floor(player.getEntityBoundingBox().minY) - 1.0, player.posZ);
		return player.worldObj.getBlockState(below).getBlock().slipperiness;
	}
}
