package com.urntt.version.mixin.client.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.combat.AttackStrength;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** {@link Features#HAND_DIP}: how high the hand wants to be while it holds the same item, 1 in vanilla. */
@Mixin(ItemRenderer.class)
public abstract class HandDipMixin {
	@Shadow
	@Final
	private Minecraft mc;

	@ModifyConstant(method = "updateEquippedItem", constant = @Constant(floatValue = 1.0F))
	private float version$handHeight(final float vanilla) {
		if (VersionRules.client(Features.HAND_DIP) != GameVersion.V26_4_1) {
			return vanilla;
		}
		float strength = AttackStrength.of(this.mc.thePlayer).swapScale(this.mc.thePlayer, 1.0F);
		return strength * strength * strength;
	}
}
