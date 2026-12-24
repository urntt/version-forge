package com.urntt.version.client.potion;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionHelper;

/**
 * {@link Features#POTION_COLORS}: the colors that potions and their particles have had since 1.19.4. Servers only tell the
 * color that 1.8.9 mixes from the effects of a mob or player, so clients have to recognize what it was mixed from.
 */
public final class PotionColors {
	/** The levels of the effects that are recognized: all that potions, beacons, and golden apples give, alone and in pairs. */
	private static final int LEVELS = 5;
	private static final int PAIR_LEVELS = 2;
	private static final int DURATION = 1;
	/** 1.8.9's effects have the numbers up to this one. */
	private static final int LAST_EFFECT = Potion.saturation.id;
	/** 26.4.1's colors ({@code MobEffects}) by 1.8.9's numbers; the others have stayed the same. */
	private static final Map<Integer, Integer> NEWER = new HashMap<>();
	/** 26.4.1's color for each that 1.8.9 mixes. */
	private static Map<Integer, Integer> mixed;

	static {
		NEWER.put(Potion.moveSpeed.id, 0x33EBFF);
		NEWER.put(Potion.moveSlowdown.id, 0x8BAFE0);
		NEWER.put(Potion.damageBoost.id, 0xFFC700);
		NEWER.put(Potion.harm.id, 0xA9656A);
		NEWER.put(Potion.jump.id, 0xFDFF84);
		NEWER.put(Potion.resistance.id, 0x9146F0);
		NEWER.put(Potion.fireResistance.id, 0xFF9900);
		NEWER.put(Potion.waterBreathing.id, 0x98DAC0);
		NEWER.put(Potion.invisibility.id, 0xF6F6F6);
		NEWER.put(Potion.nightVision.id, 0xC2FF66);
		NEWER.put(Potion.poison.id, 0x87A363);
		NEWER.put(Potion.wither.id, 0x736156);
	}

	private PotionColors() {
	}

	/** The color to draw instead of {@code vanilla}, which 1.8.9 has mixed. */
	public static int shown(final int vanilla) {
		if (!ClientProxy.controller().draws(Features.POTION_COLORS)) {
			return vanilla;
		}
		if (mixed == null) {
			mixed = mixAll();
		}
		return mixed.getOrDefault(vanilla, vanilla);
	}

	/** What 26.4.1 mixes from {@code effects} ({@code PotionContents.getColorOptional}), or {@code none} if they do not show. */
	private static int mix(final Iterable<PotionEffect> effects, final int none) {
		int red = 0;
		int green = 0;
		int blue = 0;
		int parts = 0;
		for (PotionEffect effect : effects) {
			if (effect.getIsShowParticles()) {
				int color = NEWER.getOrDefault(effect.getPotionID(), Potion.potionTypes[effect.getPotionID()].getLiquidColor());
				int weight = effect.getAmplifier() + 1;
				red += weight * (color >> 16 & 0xFF);
				green += weight * (color >> 8 & 0xFF);
				blue += weight * (color & 0xFF);
				parts += weight;
			}
		}
		return parts == 0 ? none : red / parts << 16 | green / parts << 8 | blue / parts;
	}

	private static Map<Integer, Integer> mixAll() {
		Map<Integer, Integer> all = new HashMap<>();
		for (int first = 1; first <= LAST_EFFECT; first++) {
			for (int level = 0; level < LEVELS; level++) {
				add(all, new PotionEffect(first, DURATION, level));
			}
		}
		for (int first = 1; first <= LAST_EFFECT; first++) {
			for (int second = first + 1; second <= LAST_EFFECT; second++) {
				for (int levels = 0; levels < PAIR_LEVELS * PAIR_LEVELS; levels++) {
					add(all, new PotionEffect(first, DURATION, levels % PAIR_LEVELS), new PotionEffect(second, DURATION, levels / PAIR_LEVELS));
				}
			}
		}
		return all;
	}

	/** What is mixed from fewer effects is more likely. */
	private static void add(final Map<Integer, Integer> all, final PotionEffect... effects) {
		List<PotionEffect> list = Arrays.asList(effects);
		int vanilla = PotionHelper.calcPotionLiquidColor(list);
		all.putIfAbsent(vanilla, mix(list, vanilla));
	}
}
