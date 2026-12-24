package com.urntt.version.enchantment;

import com.urntt.version.feature.Features;
import com.urntt.version.hand.Offhand;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** {@link Features#MENDING}: collected experience repairs what the player holds and wears ({@code ExperienceOrb.repairPlayerItems}). */
public final class Mending {
	private static final int DURABILITY_PER_POINT = 2;

	private Mending() {
	}

	/** Repairs items one after another in a random order. Answers with the experience that is left for the player. */
	public static int repair(final EntityPlayer player, final int experience) {
		List<ItemStack> damaged = new ArrayList<>();
		addIfDamaged(player, player.getHeldItem(), damaged);
		addIfDamaged(player, Offhand.get(player), damaged);
		for (ItemStack armor : player.inventory.armorInventory) {
			addIfDamaged(player, armor, damaged);
		}
		int left = experience;
		while (left > 0 && !damaged.isEmpty()) {
			ItemStack stack = damaged.remove(player.getRNG().nextInt(damaged.size()));
			int most = left * DURABILITY_PER_POINT;
			int repaired = Math.min(most, stack.getItemDamage());
			stack.setItemDamage(stack.getItemDamage() - repaired);
			left -= repaired * left / most;
		}
		return left;
	}

	private static void addIfDamaged(final EntityPlayer player, final ItemStack stack, final List<ItemStack> damaged) {
		if (stack != null && stack.isItemDamaged() && NewerEnchantment.MENDING.level(stack, player.worldObj) > 0) {
			damaged.add(stack);
		}
	}
}
