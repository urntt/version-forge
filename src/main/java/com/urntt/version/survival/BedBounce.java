package com.urntt.version.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.entity.Restitution;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;

/** {@link Features#BED_BOUNCE}. */
public final class BedBounce {
	/** How much of its speed a bed gives back. */
	private static final double RESTITUTION = 0.75F;

	private BedBounce() {
	}

	/** When {@code entity} lands on a bed. Returns whether it bounces. */
	public static boolean bounce(final Entity entity) {
		// The client of a player moves them.
		return VersionRules.version(Features.BED_BOUNCE, entity) == GameVersion.V26_4_1 && !(entity instanceof EntityPlayerMP)
				&& Restitution.bounce(entity, RESTITUTION);
	}
}
