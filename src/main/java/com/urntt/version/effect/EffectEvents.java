package com.urntt.version.effect;

import com.urntt.version.network.EffectsPayload;
import com.urntt.version.network.GlowPayload;
import com.urntt.version.network.VersionNetworking;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** What the server does for {@link NewerEffect}s in every tick of a world, and tells of entities that come near. */
public final class EffectEvents {
	@SubscribeEvent
	public void onWorldTick(final TickEvent.WorldTickEvent event) {
		if (event.phase == TickEvent.Phase.END) {
			Glowing.update(event.world);
		}
	}

	/** Whoever comes near an entity gets to know its several effects and the color in which it glows, too. */
	@SubscribeEvent
	public void onTracked(final PlayerEvent.StartTracking event) {
		int[] effects = event.target instanceof ShownEffects ? ((ShownEffects) event.target).version$shownEffects() : ShownEffects.NONE;
		if (effects.length > 0 && event.entityPlayer instanceof EntityPlayerMP) {
			VersionNetworking.sendEffects((EntityPlayerMP) event.entityPlayer, new EffectsPayload(event.target.getEntityId(), effects));
		}
		int color = ((Glowing) event.target).version$color();
		if (color != Glowing.WHITE && event.entityPlayer instanceof EntityPlayerMP) {
			VersionNetworking.sendGlow((EntityPlayerMP) event.entityPlayer, new GlowPayload(event.target.getEntityId(), color));
		}
	}
}
