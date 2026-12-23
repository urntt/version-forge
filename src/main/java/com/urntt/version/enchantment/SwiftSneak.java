package com.urntt.version.enchantment;

import com.urntt.version.feature.Features;
import net.minecraft.entity.player.EntityPlayer;

/** Swift Sneak of {@link Features#WALKER_ENCHANTS}, which only the player's own client has to know. */
public final class SwiftSneak {
	private static final int LEGGINGS = 2;
	private static final double PER_LEVEL = 0.15;

	private SwiftSneak() {
	}

	/** Which part of the walking speed is left while {@code player} sneaks, of which there is {@code vanilla} without it. */
	public static double speed(final EntityPlayer player, final double vanilla) {
		return player == null ? vanilla
				: Math.min(vanilla + PER_LEVEL * NewerEnchantment.SWIFT_SNEAK.level(player.getEquipmentInSlot(LEGGINGS), player.worldObj), 1.0);
	}
}
