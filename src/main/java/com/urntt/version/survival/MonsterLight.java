package com.urntt.version.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.util.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;

/** Where blocks are too bright for monsters with {@link Features#SPAWN_DARK} ({@code Monster.isDarkEnoughToSpawn}). */
public final class MonsterLight {
	/** The only dimension of 26.4.1 in which the light of blocks does not count. */
	private static final int NETHER = -1;

	private MonsterLight() {
	}

	/** Whether 26.4.1's rule applies and forbids monsters at {@code pos}, whatever the light of the sky. */
	public static boolean forbids(final World world, final BlockPos pos) {
		return VersionRules.server(Features.SPAWN_DARK) == GameVersion.V26_4_1 && world.provider.getDimensionId() != NETHER
				&& world.getLightFor(EnumSkyBlock.BLOCK, pos) > 0;
	}
}
