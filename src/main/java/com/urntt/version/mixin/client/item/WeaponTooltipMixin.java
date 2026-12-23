package com.urntt.version.mixin.client.item;

import com.google.common.collect.Multimap;
import com.urntt.version.VersionRules;
import com.urntt.version.combat.WeaponDamage;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The damage of {@link Features#WEAPONS} in tooltips. */
@Mixin(ItemStack.class)
public abstract class WeaponTooltipMixin {
	@Redirect(method = "getTooltip",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;getAttributeModifiers()Lcom/google/common/collect/Multimap;"))
	private Multimap<String, AttributeModifier> version$weaponDamage(final ItemStack stack) {
		return VersionRules.client(Features.WEAPONS) == GameVersion.V26_4_1 ? WeaponDamage.newerAttributes(stack)
				: stack.getAttributeModifiers();
	}
}
