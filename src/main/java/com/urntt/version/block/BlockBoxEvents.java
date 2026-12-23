package com.urntt.version.block;

import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Tells {@link BlockBoxes} once per tick which versions are chosen. */
public final class BlockBoxEvents {
	@SubscribeEvent
	public void onClientTick(final TickEvent.ClientTickEvent event) {
		if (event.phase == TickEvent.Phase.START) {
			BlockBoxes.updateClient();
		}
	}

	@SubscribeEvent
	public void onServerTick(final TickEvent.ServerTickEvent event) {
		if (event.phase == TickEvent.Phase.START) {
			BlockBoxes.updateServer();
		}
	}
}
