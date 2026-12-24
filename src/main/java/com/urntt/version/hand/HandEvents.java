package com.urntt.version.hand;

import com.urntt.version.network.HandsPayload;
import com.urntt.version.network.VersionNetworking;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Keeps the offhands of the server's players, and what clients know of their hands, up to date. */
public final class HandEvents {
	@SubscribeEvent
	public void onPlayerTick(final TickEvent.PlayerTickEvent event) {
		if (event.phase == TickEvent.Phase.END && event.player instanceof EntityPlayerMP && event.player.isEntityAlive()) {
			Offhand.tick((EntityPlayerMP) event.player);
		}
	}

	@SubscribeEvent
	public void onTracked(final PlayerEvent.StartTracking event) {
		if (event.target instanceof EntityPlayerMP && event.entityPlayer instanceof EntityPlayerMP) {
			HandsPayload hands = HandsPayload.of((EntityPlayerMP) event.target);
			if (!hands.isUsual()) {
				VersionNetworking.sendHands((EntityPlayerMP) event.entityPlayer, hands);
			}
		}
	}

	/** Whoever respawns is a new player to the game. */
	@SubscribeEvent
	public void onCloned(final PlayerEvent.Clone event) {
		((TwoHandedPlayer) event.entityPlayer).version$setLeftHanded(((TwoHandedPlayer) event.original).version$isLeftHanded());
	}
}
