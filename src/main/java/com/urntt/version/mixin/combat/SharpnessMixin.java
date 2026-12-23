package com.urntt.version.mixin.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.enchantment.EnchantmentDamage;
import net.minecraft.entity.EnumCreatureAttribute;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#SHARPNESS}, for the damage on the server and for the item's tooltip on the client. */
@Mixin(EnchantmentDamage.class)
public abstract class SharpnessMixin {
	@Unique
	private static final int version$SHARPNESS = 0;
	@Unique
	private static final float version$FURTHER_LEVEL = 0.5F;

	@Shadow
	@Final
	public int damageType;

	@Inject(method = "calcDamageByCreature", at = @At("HEAD"), cancellable = true)
	private void version$sharpness(final int level, final EnumCreatureAttribute target, final CallbackInfoReturnable<Float> info) {
		if (this.damageType == version$SHARPNESS && level > 0 && VersionRules.here(Features.SHARPNESS) == GameVersion.V26_4_1) {
			info.setReturnValue(1.0F + version$FURTHER_LEVEL * (level - 1));
		}
	}
}
