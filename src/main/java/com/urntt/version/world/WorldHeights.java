package com.urntt.version.world;

import java.util.function.ToIntFunction;
import net.minecraft.world.World;

/** How far down and up worlds go: from 0 to 255 in 1.8.9, and further with a mod that gives them more, such as version-extra. */
public final class WorldHeights {
	/** The lowest height of each world, which 1.8.9 has no method for. */
	private static ToIntFunction<World> bottoms = world -> 0;

	private WorldHeights() {
	}

	/** For the mod that makes worlds go further down. */
	public static void setBottoms(final ToIntFunction<World> lowest) {
		bottoms = lowest;
	}

	public static int bottom(final World world) {
		return bottoms.applyAsInt(world);
	}

	/** The height above the highest one that has blocks. */
	public static int top(final World world) {
		return world.getHeight();
	}
}
