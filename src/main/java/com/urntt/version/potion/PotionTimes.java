package com.urntt.version.potion;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.item.ItemPotion;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionHelper;

/**
 * How long potions last ({@code Potions}): {@link Features#POTION_TIMES}, and {@link Features#SPLASH_POTIONS}, which last as
 * long as when someone drinks them.
 */
public final class PotionTimes {
	private static final int SPLASH = 16384;
	/** What 1.8.9 leaves of the time when a potion is thrown, and what it adds before it rounds. */
	private static final double SPLASH_PART = 0.75;
	private static final double ROUNDING = 0.5;
	private static final int OLDER_EXTENDED = 2400;
	private static final int NEWER_EXTENDED = 1800;
	private static final int OLDER_STRONG_POISON = 450;
	private static final int NEWER_STRONG_POISON = 432;
	private static final int NEWER_TIMES = 1 << 16;
	private static final int NEWER_SPLASH = 1 << 17;

	/** What was worked out, by the number of the potion and which of the features follow 26.4.1. */
	private static final Map<Integer, List<PotionEffect>> KNOWN = new ConcurrentHashMap<>();

	private PotionTimes() {
	}

	/** The effects of the potion {@code number}, for which 1.8.9 has {@code vanilla}, on the side of the current thread. */
	public static List<PotionEffect> of(final int number, final List<PotionEffect> vanilla) {
		if (vanilla == null) {
			return null;
		}
		int newer = (VersionRules.here(Features.POTION_TIMES) == GameVersion.V26_4_1 ? NEWER_TIMES : 0)
				| (ItemPotion.isSplash(number) && VersionRules.here(Features.SPLASH_POTIONS) == GameVersion.V26_4_1 ? NEWER_SPLASH : 0);
		return newer == 0 ? vanilla : KNOWN.computeIfAbsent(number & 0xFFFF | newer, key -> workOut(number, vanilla, newer));
	}

	private static List<PotionEffect> workOut(final int number, final List<PotionEffect> vanilla, final int newer) {
		boolean isSplash = ItemPotion.isSplash(number);
		List<PotionEffect> drunk = isSplash ? PotionHelper.getPotionEffects(number & ~SPLASH, false) : vanilla;
		if (drunk == null || drunk.size() != vanilla.size()) {
			return vanilla;
		}
		List<PotionEffect> effects = new ArrayList<>();
		for (int i = 0; i < vanilla.size(); i++) {
			PotionEffect effect = vanilla.get(i);
			int older = drunk.get(i).getDuration();
			int whole = (newer & NEWER_TIMES) == 0 ? older : newerTime(effect, older);
			int duration;
			if (!isSplash || (newer & NEWER_SPLASH) != 0) {
				duration = whole;
			} else if (whole == older) {
				duration = effect.getDuration();
			} else {
				duration = (int) Math.round(whole * SPLASH_PART + ROUNDING);
			}
			PotionEffect changed = new PotionEffect(effect.getPotionID(), duration, effect.getAmplifier(), effect.getIsAmbient(),
					effect.getIsShowParticles());
			changed.setSplashPotion(isSplash);
			effects.add(changed);
		}
		return effects;
	}

	private static int newerTime(final PotionEffect effect, final int older) {
		if (effect.getPotionID() == Potion.poison.id && effect.getAmplifier() == 1 && older == OLDER_STRONG_POISON) {
			return NEWER_STRONG_POISON;
		}
		boolean isShorter = effect.getPotionID() == Potion.poison.id || effect.getPotionID() == Potion.regeneration.id;
		return isShorter && older == OLDER_EXTENDED ? NEWER_EXTENDED : older;
	}
}
