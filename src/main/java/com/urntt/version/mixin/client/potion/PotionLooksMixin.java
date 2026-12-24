package com.urntt.version.mixin.client.potion;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.potion.CreativePotions;
import com.urntt.version.client.potion.PotionColors;
import com.urntt.version.feature.Features;
import com.urntt.version.potion.PotionItems;
import java.util.List;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** How potions look, and {@link Features#LINGERING_POTIONS} in tooltips and the creative inventory. */
@Mixin(ItemPotion.class)
public abstract class PotionLooksMixin {
	@Inject(method = "getColorFromDamage", at = @At("RETURN"), cancellable = true)
	private void version$color(final int meta, final CallbackInfoReturnable<Integer> cir) {
		cir.setReturnValue(PotionColors.shown(cir.getReturnValue()));
	}

	/** {@link Features#POTION_GLINT}: only enchanted ones glint, as other items do. */
	@Inject(method = "hasEffect", at = @At("HEAD"), cancellable = true)
	private void version$glint(final ItemStack stack, final CallbackInfoReturnable<Boolean> cir) {
		if (ClientProxy.controller().draws(Features.POTION_GLINT)) {
			cir.setReturnValue(stack.isItemEnchanted());
		}
	}

	@Redirect(method = "addInformation", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/item/ItemPotion;getEffects(Lnet/minecraft/item/ItemStack;)Ljava/util/List;"))
	private List<PotionEffect> version$describe(final ItemPotion item, final ItemStack stack) {
		return PotionItems.lingersHere(stack) ? PotionItems.effects(stack) : item.getEffects(stack);
	}

	@Inject(method = "getSubItems", at = @At("RETURN"))
	private void version$list(final Item item, final CreativeTabs tab, final List<ItemStack> items, final CallbackInfo info) {
		CreativePotions.addLingering(items);
	}
}
