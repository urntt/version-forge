package com.urntt.version.mixin.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.combat.DamageRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#PROTECTION}, which vanilla only asks for when the server hurts someone. */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
	@Inject(method = "getEnchantmentModifierDamage", at = @At("HEAD"), cancellable = true)
	private static void version$protection(final ItemStack[] armor, final DamageSource source,
			final CallbackInfoReturnable<Integer> info) {
		if (VersionRules.server(Features.PROTECTION) == GameVersion.V26_4_1) {
			info.setReturnValue(DamageRules.protection(armor, source));
		}
	}
}
