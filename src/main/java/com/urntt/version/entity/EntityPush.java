package com.urntt.version.entity;

import com.urntt.version.command.team.CollisionRule;
import com.urntt.version.feature.Features;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Who can be pushed in 26.4.1 ({@code Entity.isPushable} and {@code EntitySelector.pushableBy}), which decides both
 * {@link Features#ENTITY_PUSH} and who is crammed.
 */
public final class EntityPush {
	private EntityPush() {
	}

	/** Living entities can only be pushed while they are alive, not on a ladder, and not spectating. */
	public static boolean isPushable(final Entity entity) {
		if (!entity.canBePushed() || entity instanceof EntityPlayer && ((EntityPlayer) entity).isSpectator()) {
			return false;
		}
		return !(entity instanceof EntityLivingBase) || entity.isEntityAlive() && !((EntityLivingBase) entity).isOnLadder();
	}

	/** The same for one that {@code pusher} pushes, whose teams may be against it. */
	public static boolean isPushableBy(final Entity pusher, final Entity entity) {
		return isPushable(entity) && CollisionRule.allows(pusher, entity);
	}

	/** Whether both ride the same vehicle, or one of them the other. */
	public static boolean shareVehicle(final Entity entity, final Entity other) {
		return vehicle(entity) == vehicle(other);
	}

	private static Entity vehicle(final Entity entity) {
		Entity vehicle = entity;
		while (vehicle.ridingEntity != null) {
			vehicle = vehicle.ridingEntity;
		}
		return vehicle;
	}
}
