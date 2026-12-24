package com.urntt.version.mixin.potion;

import com.urntt.version.potion.PotionItems;
import com.urntt.version.potion.TipNames;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tipped arrows are called after their potion. */
@Mixin(Item.class)
public abstract class ArrowNameMixin {
	@Inject(method = "getItemStackDisplayName", at = @At("HEAD"), cancellable = true)
	private void version$name(final ItemStack stack, final CallbackInfoReturnable<String> cir) {
		if (PotionItems.isTippedHere(stack)) {
			cir.setReturnValue(TipNames.of(stack));
		}
	}
}
