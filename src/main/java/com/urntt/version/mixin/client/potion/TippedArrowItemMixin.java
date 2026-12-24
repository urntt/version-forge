package com.urntt.version.mixin.client.potion;

import com.urntt.version.client.potion.CarriedPotions;
import com.urntt.version.client.potion.CreativePotions;
import com.urntt.version.feature.Features;
import com.urntt.version.potion.PotionItems;
import java.util.List;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#TIPPED_ARROWS} as items: their color, their tooltip, and their place in the creative inventory. */
@Mixin(Item.class)
public abstract class TippedArrowItemMixin {
	@Inject(method = "getColorFromItemStack", at = @At("HEAD"), cancellable = true)
	private void version$color(final ItemStack stack, final int layer, final CallbackInfoReturnable<Integer> cir) {
		if (layer == 0 && PotionItems.isTippedHere(stack)) {
			cir.setReturnValue(CarriedPotions.color(stack));
		}
	}

	@Inject(method = "addInformation", at = @At("HEAD"))
	private void version$describe(final ItemStack stack, final EntityPlayer player, final List<String> tooltip, final boolean advanced,
			final CallbackInfo info) {
		if (PotionItems.isTippedHere(stack)) {
			Items.potionitem.addInformation(PotionItems.described(stack), player, tooltip, advanced);
		}
	}

	@Inject(method = "getSubItems", at = @At("RETURN"))
	private void version$list(final Item item, final CreativeTabs tab, final List<ItemStack> items, final CallbackInfo info) {
		if (item == Items.arrow) {
			CreativePotions.addTipped(items);
		}
	}
}
