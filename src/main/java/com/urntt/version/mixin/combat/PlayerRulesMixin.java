package com.urntt.version.mixin.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.combat.DamageRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.FoodStats;
import net.minecraftforge.common.ISpecialArmor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#ARMOR} and {@link Features#PEACEFUL_FOOD} of players. */
@Mixin(EntityPlayer.class)
public abstract class PlayerRulesMixin {
	@Shadow
	protected abstract void damageArmor(float damage);

	/** Armor of other mods that decides itself how it protects keeps doing so, together with what is worn next to it. */
	@Redirect(method = "damageEntity", at = @At(value = "INVOKE", remap = false,
			target = "Lnet/minecraftforge/common/ISpecialArmor$ArmorProperties;applyArmor(Lnet/minecraft/entity/EntityLivingBase;[Lnet/minecraft/item/ItemStack;Lnet/minecraft/util/DamageSource;D)F"))
	private float version$applyArmor(final EntityLivingBase player, final ItemStack[] armor, final DamageSource source,
			final double damage) {
		if (VersionRules.version(Features.ARMOR, player) != GameVersion.V26_4_1 || DamageRules.isSpecial(armor)) {
			return ISpecialArmor.ArmorProperties.applyArmor(player, armor, source, damage);
		}
		if (source.isUnblockable()) {
			return (float) damage;
		}
		this.damageArmor((float) damage);
		return DamageRules.afterArmor(player, (float) damage);
	}

	/** Vanilla asks this on peaceful difficulty, before it fills up the food bar. */
	@Redirect(method = "onLivingUpdate",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/util/FoodStats;needFood()Z"))
	private boolean version$fillsUpFood(final FoodStats food) {
		return food.needFood()
				&& VersionRules.version(Features.PEACEFUL_FOOD, (EntityPlayer) (Object) this) != GameVersion.V1_7_10;
	}
}
