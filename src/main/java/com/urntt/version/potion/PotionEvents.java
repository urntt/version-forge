package com.urntt.version.potion;

import com.urntt.version.network.PotionPayload;
import com.urntt.version.network.VersionNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Tells clients about tipped arrows and lingering potions. */
public final class PotionEvents {
	@SubscribeEvent
	public void onTracked(final PlayerEvent.StartTracking event) {
		if (event.target instanceof CarriesPotion && ((CarriesPotion) event.target).version$potion() != null
				&& event.entityPlayer instanceof EntityPlayerMP) {
			VersionNetworking.sendPotion((EntityPlayerMP) event.entityPlayer, payload(event.target));
		}
	}

	/** Tells everyone who sees {@code carrier} what it carries now. */
	public static void tell(final Entity carrier) {
		PotionPayload payload = payload(carrier);
		((WorldServer) carrier.worldObj).getEntityTracker().getTrackingPlayers(carrier)
				.forEach(player -> VersionNetworking.sendPotion((EntityPlayerMP) player, payload));
	}

	private static PotionPayload payload(final Entity carrier) {
		return new PotionPayload(carrier.getEntityId(), ((CarriesPotion) carrier).version$potion());
	}
}
