package com.urntt.version.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.player.EntityPlayer;

/**
 * {@link Features#EXHAUSTION}: what makes a player hungry. 26.4.1 ({@code FoodConstants}, {@code HungerMobEffect}, and the
 * damage types) takes a fraction of what 1.8.9 does, and nothing for walking.
 */
public final class Exhaustion {
	/** Both a jump and a jump while sprinting cost a quarter. */
	public static final float JUMP = 1.0F / 4.0F;
	public static final float SWIM = 2.0F / 3.0F;
	public static final float WALK = 0.0F;
	/** What someone suffers from inside, such as poison, costs nothing in either version. */
	public static final float DAMAGE = 1.0F / 3.0F;
	public static final float MINE = 1.0F / 5.0F;
	public static final float HUNGER = 1.0F / 5.0F;

	private Exhaustion() {
	}

	/** What costs {@code player} the exhaustion {@code vanilla} in 1.8.9, of which {@code part} is left. */
	public static float of(final EntityPlayer player, final float vanilla, final float part) {
		return VersionRules.version(Features.EXHAUSTION, player) == GameVersion.V26_4_1 ? vanilla * part : vanilla;
	}
}
