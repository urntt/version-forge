package com.urntt.version.mixin.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * {@link Features#SWORD_BLOCK}: the server sends the inventory again when a use that takes time did not start, which would
 * interrupt a player who blocks for themselves with each click. A sword that does nothing takes no time.
 */
@Mixin(ItemInWorldManager.class)
public abstract class SwordUseMixin {
	@Redirect(method = "tryUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;getMaxItemUseDuration()I"))
	private int version$useDuration(final ItemStack used, final EntityPlayer player, final World world, final ItemStack held) {
		return used.getItem() instanceof ItemSword && VersionRules.version(Features.SWORD_BLOCK, player) == GameVersion.V26_4_1
				? 0 : used.getMaxItemUseDuration();
	}
}
