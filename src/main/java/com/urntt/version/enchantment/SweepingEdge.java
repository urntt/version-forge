package com.urntt.version.enchantment;

import com.urntt.version.combat.SweepAttack;
import com.urntt.version.feature.Features;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** {@link Features#SWEEPING_EDGE}, which makes a {@link SweepAttack} stronger ({@code Attributes.SWEEPING_DAMAGE_RATIO}). */
public final class SweepingEdge {
	private SweepingEdge() {
	}

	/** Which part of the damage to the target those next to it take, too. */
	public static float ratio(final ItemStack sword, final World world) {
		int level = NewerEnchantment.SWEEPING_EDGE.level(sword, world);
		return (float) level / (level + 1);
	}
}
