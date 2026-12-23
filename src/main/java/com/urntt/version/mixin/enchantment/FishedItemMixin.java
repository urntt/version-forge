package com.urntt.version.mixin.enchantment;

import com.urntt.version.enchantment.LootSource;
import java.util.Random;
import net.minecraft.item.ItemStack;
import net.minecraft.util.WeightedRandomFishable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Fished items can have enchantments that enchanting tables do not offer. */
@Mixin(WeightedRandomFishable.class)
public abstract class FishedItemMixin {
	@Redirect(method = "getItemStack", at = @At(value = "INVOKE", target = "Lnet/minecraft/enchantment/EnchantmentHelper;addRandomEnchantment(Ljava/util/Random;Lnet/minecraft/item/ItemStack;I)Lnet/minecraft/item/ItemStack;"))
	private ItemStack version$enchant(final Random random, final ItemStack stack, final int cost) {
		return LootSource.FISHING.enchant(random, stack, cost);
	}
}
