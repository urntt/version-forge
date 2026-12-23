package com.urntt.version.tick;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Tells {@link ServerTicks} about the server's ticks. */
public final class TickEvents {
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onServerTick(final TickEvent.ServerTickEvent event) {
		if (event.phase == TickEvent.Phase.START) {
			Ticks.server().onTickStart(MinecraftServer.getServer());
		} else {
			Ticks.server().onTickEnd();
		}
	}
}
