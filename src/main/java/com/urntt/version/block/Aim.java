package com.urntt.version.block;

import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * Tells the lines along which a player looks for a block from those of projectiles and of the sight of mobs, which 1.8.9
 * all traces in the same way. Only the former follow the features about aiming, such as
 * {@link com.urntt.version.feature.Features#CROP_OUTLINE}.
 */
public final class Aim {
	private static final ThreadLocal<Boolean> IS_AIM = ThreadLocal.withInitial(() -> false);

	private Aim() {
	}

	/** Whether the current thread is tracing the look of a player. */
	public static boolean isAim() {
		return IS_AIM.get();
	}

	/** Traces the look of a player from {@code start} to {@code end}, with vanilla's options. */
	public static MovingObjectPosition trace(final World world, final Vec3 start, final Vec3 end, final boolean hitsFluids,
			final boolean needsCollision, final boolean returnsMiss) {
		IS_AIM.set(true);
		try {
			return world.rayTraceBlocks(start, end, hitsFluids, needsCollision, returnsMiss);
		} finally {
			IS_AIM.set(false);
		}
	}
}
