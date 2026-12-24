package com.urntt.version.advancement;

import net.minecraft.entity.Entity;
import net.minecraft.util.DamageSource;

/** Damage between a player and someone else, or a death from it. */
public final class Hit {
	/** Whom the player hit, or who hit the player. */
	final Entity other;
	final DamageSource source;
	/** Before armor. */
	final float amount;
	final boolean isBlocked;

	public Hit(final Entity other, final DamageSource source, final float amount, final boolean isBlocked) {
		this.other = other;
		this.source = source;
		this.amount = amount;
		this.isBlocked = isBlocked;
	}
}
