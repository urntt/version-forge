package com.urntt.version.effect;

import com.urntt.version.network.GlowPayload;
import com.urntt.version.network.VersionNetworking;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** What the server does for {@link NewerEffect}s in every tick of a world. */
public final class EffectEvents {
	@SubscribeEvent
	public void onWorldTick(final TickEvent.WorldTickEvent event) {
		if (event.phase == TickEvent.Phase.END) {
			Glowing.update(event.world);
		}
	}

	/** Whoever comes near a glowing entity gets to know its color, too. */
	@SubscribeEvent
	public void onTracked(final PlayerEvent.StartTracking event) {
		int color = ((Glowing) event.target).version$color();
		if (color != Glowing.WHITE && event.entityPlayer instanceof EntityPlayerMP) {
			VersionNetworking.sendGlow((EntityPlayerMP) event.entityPlayer, new GlowPayload(event.target.getEntityId(), color));
		}
	}
}
