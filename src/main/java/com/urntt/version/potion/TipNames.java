package com.urntt.version.potion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.StatCollector;

/** What tipped arrows are called. */
public final class TipNames {
	private static final String OTHER = "item.version.tipped_arrow";
	private static final Map<Integer, String> BY_EFFECT = new HashMap<>();

	static {
		BY_EFFECT.put(Potion.moveSpeed.id, "item.version.tipped_arrow.swiftness");
		BY_EFFECT.put(Potion.moveSlowdown.id, "item.version.tipped_arrow.slowness");
		BY_EFFECT.put(Potion.damageBoost.id, "item.version.tipped_arrow.strength");
		BY_EFFECT.put(Potion.heal.id, "item.version.tipped_arrow.healing");
		BY_EFFECT.put(Potion.harm.id, "item.version.tipped_arrow.harming");
		BY_EFFECT.put(Potion.jump.id, "item.version.tipped_arrow.leaping");
		BY_EFFECT.put(Potion.regeneration.id, "item.version.tipped_arrow.regeneration");
		BY_EFFECT.put(Potion.fireResistance.id, "item.version.tipped_arrow.fire_resistance");
		BY_EFFECT.put(Potion.waterBreathing.id, "item.version.tipped_arrow.water_breathing");
		BY_EFFECT.put(Potion.invisibility.id, "item.version.tipped_arrow.invisibility");
		BY_EFFECT.put(Potion.nightVision.id, "item.version.tipped_arrow.night_vision");
		BY_EFFECT.put(Potion.weakness.id, "item.version.tipped_arrow.weakness");
		BY_EFFECT.put(Potion.poison.id, "item.version.tipped_arrow.poison");
	}

	private static final List<IntFunction<String>> OF_OTHER_MODS = new ArrayList<>();

	private TipNames() {
	}

	/** The {@code names} have the key of the text for the number of a potion, or {@code null}. */
	public static void add(final IntFunction<String> names) {
		OF_OTHER_MODS.add(names);
	}

	/** The name of the tipped arrow {@code stack}, after its first effect as vanilla does with potions. */
	public static String of(final ItemStack stack) {
		if (!PotionItems.hasCustomEffects(stack)) {
			int potion = stack.getTagCompound().getInteger(PotionItems.TIP);
			for (IntFunction<String> names : OF_OTHER_MODS) {
				String key = names.apply(potion);
				if (key != null) {
					return StatCollector.translateToLocal(key);
				}
			}
		}
		List<PotionEffect> effects = PotionItems.effects(stack);
		String key = effects.isEmpty() ? OTHER : BY_EFFECT.getOrDefault(effects.get(0).getPotionID(), OTHER);
		return StatCollector.translateToLocal(key);
	}
}
