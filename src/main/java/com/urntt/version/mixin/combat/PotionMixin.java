package com.urntt.version.mixin.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.combat.PotionStrength;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.potion.Potion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#STRENGTH}: the server changes the attributes of those who get an effect. */
@Mixin(Potion.class)
public abstract class PotionMixin {
	@Redirect(method = "applyAttributesModifiersToEntity", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/potion/Potion;getAttributeModifierAmount(ILnet/minecraft/entity/ai/attributes/AttributeModifier;)D"))
	private double version$amount(final Potion potion, final int amplifier, final AttributeModifier modifier) {
		return version$isNewer(modifier) ? PotionStrength.amount(modifier, amplifier)
				: potion.getAttributeModifierAmount(amplifier, modifier);
	}

	@Redirect(method = "applyAttributesModifiersToEntity", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/ai/attributes/AttributeModifier;getOperation()I"))
	private int version$operation(final AttributeModifier modifier) {
		return version$isNewer(modifier) ? PotionStrength.ADD : modifier.getOperation();
	}

	@Unique
	private static boolean version$isNewer(final AttributeModifier modifier) {
		return PotionStrength.isOne(modifier) && VersionRules.server(Features.STRENGTH) == GameVersion.V26_4_1;
	}
}
