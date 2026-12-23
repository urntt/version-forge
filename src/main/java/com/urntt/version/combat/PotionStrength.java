package com.urntt.version.combat;

import com.urntt.version.feature.Features;
import java.util.UUID;
import net.minecraft.entity.ai.attributes.AttributeModifier;

/**
 * {@link Features#STRENGTH}: how Strength and Weakness change the damage of attacks in 26.4.1 ({@code MobEffects}): by a
 * fixed amount for each level.
 */
public final class PotionStrength {
	/** The operation that adds an amount; 1.8.9's Strength multiplies. */
	public static final int ADD = 0;
	/** The ids 1.8.9 gives the two effects' modifiers. */
	private static final UUID STRENGTH = UUID.fromString("648D7064-6A60-4F59-8ABE-C2C23A6DD7A9");
	private static final UUID WEAKNESS = UUID.fromString("22653B89-116E-49DC-9B6B-9971489B5BE5");
	private static final double STRENGTH_DAMAGE = 3.0;
	private static final double WEAKNESS_DAMAGE = -4.0;

	private PotionStrength() {
	}

	/** Whether {@code modifier} is the one of Strength or Weakness. */
	public static boolean isOne(final AttributeModifier modifier) {
		return modifier.getID().equals(STRENGTH) || modifier.getID().equals(WEAKNESS);
	}

	/** What the effect of {@code modifier}, one of the two, adds with {@code amplifier}. */
	public static double amount(final AttributeModifier modifier, final int amplifier) {
		return (modifier.getID().equals(STRENGTH) ? STRENGTH_DAMAGE : WEAKNESS_DAMAGE) * (amplifier + 1);
	}
}
