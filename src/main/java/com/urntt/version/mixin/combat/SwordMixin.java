package com.urntt.version.mixin.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#SWORD_BLOCK}, on both sides. */
@Mixin(ItemSword.class)
public abstract class SwordMixin {
	@Redirect(method = "onItemRightClick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/player/EntityPlayer;setItemInUse(Lnet/minecraft/item/ItemStack;I)V"))
	private void version$block(final EntityPlayer player, final ItemStack sword, final int ticks) {
		if (VersionRules.version(Features.SWORD_BLOCK, player) != GameVersion.V26_4_1) {
			player.setItemInUse(sword, ticks);
		}
	}
}
