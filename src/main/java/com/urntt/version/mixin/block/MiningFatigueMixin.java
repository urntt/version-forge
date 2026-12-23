package com.urntt.version.mixin.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * {@link Features#MINING_FATIGUE}, for players on both sides: the client breaks blocks with this speed, and the server
 * checks how far a block was broken with it. Vanilla multiplies the speed by 0.3, 0.09, 0.0027, and 0.00081 for Mining
 * Fatigue I, II, III, and IV and above ({@code EntityPlayer.getBreakSpeed}). 26.4.1 multiplies it by 0.3 to the power of
 * the level ({@code Player.getDestroySpeed}). 1.7.10 took away 0.2 for each level ({@code PlayerEntity.getMiningSpeed}),
 * down to nothing from level V on.
 */
@Mixin(EntityPlayer.class)
public abstract class MiningFatigueMixin {
	private static final double FACTOR_PER_LEVEL_26_4_1 = 0.3;
	private static final float LOSS_PER_LEVEL_1_7_10 = 0.2F;

	// Forge renamed the method, so it has no name in the mappings.
	@ModifyConstant(method = "getBreakSpeed", remap = false, constant = {
			@Constant(floatValue = 0.3F), @Constant(floatValue = 0.09F), @Constant(floatValue = 0.0027F),
			@Constant(floatValue = 8.1E-4F)})
	private float version$fatigue(final float factor) {
		EntityPlayer self = (EntityPlayer) (Object) this;
		int level = self.getActivePotionEffect(Potion.digSlowdown).getAmplifier() + 1;
		switch (VersionRules.version(Features.MINING_FATIGUE, self)) {
			case V1_7_10:
				return Math.max(1.0F - level * LOSS_PER_LEVEL_1_7_10, 0.0F);
			case V26_4_1:
				return (float) Math.pow(FACTOR_PER_LEVEL_26_4_1, level);
			default:
				return factor;
		}
	}
}
