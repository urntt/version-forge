package com.urntt.version.client.water;

import com.urntt.version.water.Relighting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

/** {@link Relighting} on the client, for a player who does not follow the server, or whose server does not have the mod. */
public final class ClientRelighting {
	private static final long NANOS_PER_TICK = 4_000_000L;

	private Relighting relighting;

	/** Called after each tick in {@code world}, which is {@code null} without one. */
	public void tick(final World world) {
		if (world == null) {
			this.relighting = null;
			return;
		}
		if (this.relighting == null || this.relighting.world() != world) {
			this.relighting = new Relighting(world);
		}
		this.relighting.tick(Minecraft.getMinecraft().gameSettings.renderDistanceChunks, NANOS_PER_TICK);
	}
}
