package com.urntt.version.mixin.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemAppleGold;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#NOTCH_APPLE}. Vanilla only gives the effects on the server. */
@Mixin(ItemAppleGold.class)
public abstract class GoldenAppleMixin {
	@Unique
	private static final int version$REGENERATION_TICKS = 400;
	@Unique
	private static final int version$REGENERATION_II = 1;
	@Unique
	private static final int version$ABSORPTION_IV = 3;

	@Redirect(method = "onFoodEaten", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/player/EntityPlayer;addPotionEffect(Lnet/minecraft/potion/PotionEffect;)V"))
	private void version$give(final EntityPlayer player, final PotionEffect vanilla, final ItemStack apple, final World world,
			final EntityPlayer eater) {
		boolean newer = apple.getMetadata() > 0 && VersionRules.server(Features.NOTCH_APPLE) == GameVersion.V26_4_1;
		player.addPotionEffect(newer ? version$newer(vanilla) : vanilla);
	}

	@Unique
	private static PotionEffect version$newer(final PotionEffect vanilla) {
		if (vanilla.getPotionID() == Potion.regeneration.id) {
			return new PotionEffect(vanilla.getPotionID(), version$REGENERATION_TICKS, version$REGENERATION_II);
		}
		return vanilla.getPotionID() == Potion.absorption.id
				? new PotionEffect(vanilla.getPotionID(), vanilla.getDuration(), version$ABSORPTION_IV) : vanilla;
	}
}
