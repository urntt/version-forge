package com.urntt.version.projectile;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.Random;
import net.minecraft.entity.Entity;

/**
 * {@link Features#PROJECTILE_SPREAD}: by how much a projectile misses its direction. 26.4.1 ({@code
 * Projectile.getMovementToShoot}) takes the difference of two random numbers, which never leaves its range.
 */
public final class Spread {
	/** What vanilla multiplies its random number by, for each point of inaccuracy. */
	private static final double OLDER = 0.0075F;
	private static final double NEWER = 0.0172275;

	private Spread() {
	}

	/** What takes the place of vanilla's normally distributed number for {@code projectile}. */
	public static double next(final Entity projectile, final Random random) {
		return VersionRules.version(Features.PROJECTILE_SPREAD, projectile) == GameVersion.V26_4_1
				? (random.nextDouble() - random.nextDouble()) * (NEWER / OLDER) : random.nextGaussian();
	}
}
