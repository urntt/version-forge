package com.urntt.version.command;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.Vec3;
import net.minecraft.world.Teleporter;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** Brings entities to other dimensions without a portal, which 1.8.9's commands cannot do. */
public final class Travel {
	private static final int THE_END = 1;

	private Travel() {
	}

	/** Brings {@code entity} to a place in any dimension, and answers with it, which is another one if it is no player. */
	public static Entity to(final Entity entity, final World world, final Vec3 place, final float yaw, final float pitch) {
		if (entity.worldObj == world) {
			move(entity, place, yaw, pitch);
			return entity;
		}
		entity.mountEntity(null);
		if (entity instanceof EntityPlayerMP) {
			bring((EntityPlayerMP) entity, (WorldServer) world, place, yaw, pitch);
			return entity;
		}
		Entity copy = EntityList.createEntityByName(EntityList.getEntityString(entity), world);
		if (copy == null) {
			return entity;
		}
		copy.copyDataFromOld(entity);
		copy.dimension = world.provider.getDimensionId();
		copy.setLocationAndAngles(place.xCoord, place.yCoord, place.zCoord, yaw, pitch);
		copy.setRotationYawHead(yaw);
		// Even if its chunk is not loaded.
		copy.forceSpawn = true;
		entity.setDead();
		world.spawnEntityInWorld(copy);
		copy.forceSpawn = false;
		return copy;
	}

	private static void move(final Entity entity, final Vec3 place, final float yaw, final float pitch) {
		if (entity instanceof EntityPlayerMP) {
			((EntityPlayerMP) entity).playerNetServerHandler.setPlayerLocation(place.xCoord, place.yCoord, place.zCoord, yaw, pitch);
		} else {
			entity.setLocationAndAngles(place.xCoord, place.yCoord, place.zCoord, yaw, pitch);
		}
		entity.setRotationYawHead(yaw);
	}

	private static void bring(final EntityPlayerMP player, final WorldServer world, final Vec3 place, final float yaw, final float pitch) {
		boolean isFromEnd = player.dimension == THE_END;
		player.mcServer.getConfigurationManager().transferPlayerToDimension(player, world.provider.getDimensionId(), new Teleporter(world) {
			@Override
			public void placeInPortal(final Entity entity, final float oldYaw) {
				entity.setLocationAndAngles(place.xCoord, place.yCoord, place.zCoord, yaw, pitch);
				entity.motionX = 0.0;
				entity.motionY = 0.0;
				entity.motionZ = 0.0;
			}
		});
		if (isFromEnd) {
			// The game expects players to come from there only through its portal, after which they start again.
			player.setLocationAndAngles(place.xCoord, place.yCoord, place.zCoord, yaw, pitch);
			world.spawnEntityInWorld(player);
			world.updateEntityWithOptionalForce(player, false);
			move(player, place, yaw, pitch);
		}
	}
}
