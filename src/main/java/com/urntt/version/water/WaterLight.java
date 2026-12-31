package com.urntt.version.water;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

/**
 * {@link Features#WATER_LIGHT}: how much light water and ice take away ({@code BlockBehaviour.getLightDampening}). Only what
 * works out light asks, so that grass still dies under water, for which 1.8.9 looks at the same number.
 */
public final class WaterLight {
	private static final int NEWER = 1;

	private WaterLight() {
	}

	/** Whether light in {@code world} is worked out as in 26.4.1. */
	public static boolean isNewer(final World world) {
		return VersionRules.version(Features.WATER_LIGHT, world) == GameVersion.V26_4_1;
	}

	/** Whether the versions differ about {@code block}. */
	public static boolean isDim(final Block block) {
		return block == Blocks.water || block == Blocks.flowing_water || block == Blocks.ice;
	}

	/** How much light {@code block} takes away in {@code world}, for which 1.8.9 has {@code vanilla}. */
	public static int opacity(final World world, final Block block, final int vanilla) {
		return isDim(block) && isNewer(world) ? NEWER : vanilla;
	}
}
