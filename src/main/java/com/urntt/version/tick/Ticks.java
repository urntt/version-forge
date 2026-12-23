package com.urntt.version.tick;

import com.urntt.version.feature.Features;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

/** {@link Features#TICK_COMMAND}: what the worlds on both sides ask before they move. */
public final class Ticks {
	/** What the server has told, and normal without one. */
	private static final TickRate CLIENT = new TickRate();
	private static volatile ServerTicks server = new ServerTicks();

	private Ticks() {
	}

	public static TickRate client() {
		return CLIENT;
	}

	public static ServerTicks server() {
		return server;
	}

	/** Every server starts with its normal speed. */
	public static void startServer() {
		server = new ServerTicks();
	}

	public static boolean isFrozen(final World world) {
		return !(world.isRemote ? CLIENT : server).runs();
	}

	/** Which part of the way since its last tick {@code entity} is drawn at. */
	public static float drawnPart(final Entity entity, final float partialTicks) {
		return isFrozen(entity) ? 1.0F : partialTicks;
	}

	/** Players always move, and so does what they ride. */
	public static boolean isFrozen(final Entity entity) {
		if (!isFrozen(entity.worldObj)) {
			return false;
		}
		for (Entity rider = entity; rider != null; rider = rider.riddenByEntity) {
			if (rider instanceof EntityPlayer) {
				return false;
			}
		}
		return true;
	}
}
