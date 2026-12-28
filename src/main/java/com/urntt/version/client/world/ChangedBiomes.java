package com.urntt.version.client.world;

import com.urntt.version.feature.Features;
import com.urntt.version.network.BiomesPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.world.chunk.Chunk;

/** {@link Features#WORLD_COMMANDS}: gives chunks that the client already has the new biomes of {@code /fillbiome}. */
public final class ChangedBiomes {
	private static final int LAST = 15;
	private static final int HEIGHT = 256;

	private ChangedBiomes() {
	}

	public static void onTold(final BiomesPayload changed) {
		WorldClient world = Minecraft.getMinecraft().theWorld;
		if (world == null) {
			return;
		}
		Chunk chunk = world.getChunkFromChunkCoords(changed.x, changed.z);
		// The game has an empty one for all that are too far away.
		if (chunk.isEmpty()) {
			return;
		}
		chunk.setBiomeArray(changed.biomes);
		int x = changed.x << 4;
		int z = changed.z << 4;
		// Colors of grass and water also reach into the chunks around it.
		world.markBlockRangeForRenderUpdate(x - 1, 0, z - 1, x + LAST + 1, HEIGHT, z + LAST + 1);
	}
}
