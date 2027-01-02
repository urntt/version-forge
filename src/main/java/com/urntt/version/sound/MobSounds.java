package com.urntt.version.sound;

import com.urntt.version.feature.Features;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.passive.EntitySquid;

/** {@link Features#MORE_SOUNDS}: the mobs that are silent in 1.8.9. */
public final class MobSounds {
	private MobSounds() {
	}

	/** What the names of the sounds of {@code mob} begin with, or {@code null} if it has some in 1.8.9. */
	private static String prefix(final Entity mob) {
		if (mob instanceof EntitySquid) {
			return "entity.squid.";
		}
		if (mob instanceof EntityWitch) {
			return "entity.witch.";
		}
		return mob instanceof EntitySnowman ? "entity.snow_golem." : null;
	}

	public static boolean isMissing(final Entity mob) {
		return prefix(mob) != null;
	}

	/** What the mob sounds like while nothing happens to it. Snow golems are silent then in every version. */
	public static String ambient(final Entity mob) {
		return prefix(mob) == null || mob instanceof EntitySnowman ? null : prefix(mob) + "ambient";
	}

	public static String hurt(final Entity mob, final boolean isDead) {
		return prefix(mob) == null ? null : prefix(mob) + (isDead ? "death" : "hurt");
	}
}
