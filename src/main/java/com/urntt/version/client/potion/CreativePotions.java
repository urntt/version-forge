package com.urntt.version.client.potion;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.potion.PotionItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.init.Items;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;

/** The lingering potions and tipped arrows in the creative inventory: one for each splash potion. */
public final class CreativePotions {
	private CreativePotions() {
	}

	/** Adds a lingering potion for each splash potion in {@code items}. */
	public static void addLingering(final List<ItemStack> items) {
		if (VersionRules.client(Features.LINGERING_POTIONS) == GameVersion.V26_4_1) {
			items.addAll(lingering(items));
		}
	}

	public static void addTipped(final List<ItemStack> items) {
		if (VersionRules.client(Features.TIPPED_ARROWS) == GameVersion.V26_4_1) {
			List<ItemStack> potions = new ArrayList<>();
			Items.potionitem.getSubItems(Items.potionitem, null, potions);
			for (ItemStack potion : lingering(potions)) {
				items.add(PotionItems.tipped(potion, 1));
			}
		}
	}

	private static List<ItemStack> lingering(final List<ItemStack> potions) {
		List<ItemStack> lingering = new ArrayList<>();
		for (ItemStack potion : potions) {
			if (potion.getItem() == Items.potionitem && ItemPotion.isSplash(potion.getMetadata()) && !PotionItems.isLingering(potion)) {
				lingering.add(PotionItems.lingering(potion));
			}
		}
		return lingering;
	}
}
