package com.urntt.version.advancement;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

/** What a player did to an entity with an item, or got from it. */
public final class EntityUse {
	/** May be null. */
	final Entity entity;
	/** May be null. */
	final ItemStack item;

	public EntityUse(final Entity entity, final ItemStack item) {
		this.entity = entity;
		this.item = item;
	}
}
