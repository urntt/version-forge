package com.urntt.version.survival;

import com.urntt.version.feature.Features;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** The server's rules that Forge has events for. */
public final class WorldRuleEvents {
	/** {@link Features#ORB_MERGE} for a new orb. After other mods, which may keep it out of the world. */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onEntityJoin(final EntityJoinWorldEvent event) {
		if (!event.world.isRemote && event.entity instanceof EntityXPOrb && MergedOrb.applies()
				&& ((EntityXPOrb) event.entity).xpOrbAge == 0 && MergedOrb.takeIn(event.world, (EntityXPOrb) event.entity)) {
			event.setCanceled(true);
		}
	}
}
