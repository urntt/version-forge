package com.urntt.version.client.option;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** {@link NewerOption#BIOME_BLEND} for the threads that draw chunks, which start over when it changes. */
public final class BiomeBlend {
	private static volatile int radius = NewerOption.BIOME_BLEND.defaultValue();

	/** How many blocks away the colors come from that are mixed. */
	public static int radius() {
		return radius;
	}

	/** How many more blocks around a new chunk change their color than in 1.8.9. */
	public static int widening() {
		return Math.max(radius - NewerOption.BIOME_BLEND.defaultValue(), 0);
	}

	@SubscribeEvent
	public void onClientTick(final TickEvent.ClientTickEvent event) {
		int chosen = NewerOption.BIOME_BLEND.value();
		if (event.phase == TickEvent.Phase.START && chosen != radius) {
			radius = chosen;
			Minecraft minecraft = Minecraft.getMinecraft();
			if (minecraft.theWorld != null) {
				minecraft.renderGlobal.loadRenderers();
			}
		}
	}
}
