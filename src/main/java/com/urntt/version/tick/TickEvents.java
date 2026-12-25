package com.urntt.version.tick;

import com.urntt.version.command.function.Functions;
import com.urntt.version.command.show.BossBars;
import com.urntt.version.command.world.ForcedChunks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Tells {@link ServerTicks} about the server's ticks. */
public final class TickEvents {
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onServerTick(final TickEvent.ServerTickEvent event) {
		if (event.phase == TickEvent.Phase.START) {
			Ticks.server().onTickStart(MinecraftServer.getServer());
			Functions.tick();
		} else {
			Ticks.server().onTickEnd();
			BossBars.tick();
			for (WorldServer world : MinecraftServer.getServer().worldServers) {
				ForcedChunks.tick(world);
			}
		}
	}
}
