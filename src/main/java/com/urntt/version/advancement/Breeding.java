package com.urntt.version.advancement;

import net.minecraft.entity.Entity;

/** Two animals that a player bred. */
public final class Breeding {
	final Entity parent;
	final Entity partner;
	final Entity child;

	public Breeding(final Entity parent, final Entity partner, final Entity child) {
		this.parent = parent;
		this.partner = partner;
		this.child = child;
	}
}
