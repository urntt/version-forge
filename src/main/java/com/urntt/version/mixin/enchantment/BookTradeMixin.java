package com.urntt.version.mixin.enchantment;

import com.urntt.version.enchantment.NewerEnchantment;
import java.util.Random;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.item.ItemStack;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Librarians sell books with a {@link NewerEnchantment}, too. */
@Mixin(EntityVillager.ListEnchantedBookForEmeralds.class)
public abstract class BookTradeMixin {
	@Unique
	private static final int version$MOST_EMERALDS = 64;

	@Redirect(method = "modifyMerchantRecipeList", at = @At(value = "FIELD",
			target = "Lnet/minecraft/enchantment/Enchantment;enchantmentsBookList:[Lnet/minecraft/enchantment/Enchantment;",
			opcode = Opcodes.GETSTATIC))
	private Enchantment[] version$offerNewer() {
		return NewerEnchantment.forTrades(Enchantment.enchantmentsBookList);
	}

	/** Doubles the price of a treasure. */
	@Inject(method = "modifyMerchantRecipeList", at = @At("RETURN"))
	private void version$raisePrice(final MerchantRecipeList trades, final Random random, final CallbackInfo ci) {
		MerchantRecipe trade = trades.get(trades.size() - 1);
		ItemStack emeralds = trade.getSecondItemToBuy();
		for (int id : EnchantmentHelper.getEnchantments(trade.getItemToSell()).keySet()) {
			Enchantment enchantment = Enchantment.getEnchantmentById(id);
			if (enchantment instanceof NewerEnchantment && ((NewerEnchantment) enchantment).isTreasure()) {
				emeralds.stackSize = Math.min(emeralds.stackSize * 2, version$MOST_EMERALDS);
			}
		}
	}
}
