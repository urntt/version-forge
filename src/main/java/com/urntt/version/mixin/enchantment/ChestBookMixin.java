package com.urntt.version.mixin.enchantment;

import com.urntt.version.enchantment.LootSource;
import java.util.Random;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The mod does not change what is in the chests of structures. */
@Mixin(ItemEnchantedBook.class)
public abstract class ChestBookMixin {
	@Redirect(method = "getRandom(Ljava/util/Random;III)Lnet/minecraft/util/WeightedRandomChestContent;",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/enchantment/EnchantmentHelper;addRandomEnchantment(Ljava/util/Random;Lnet/minecraft/item/ItemStack;I)Lnet/minecraft/item/ItemStack;"))
	private ItemStack version$enchant(final Random random, final ItemStack stack, final int cost) {
		return LootSource.CHEST.enchant(random, stack, cost);
	}
}
