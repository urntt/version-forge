package com.urntt.version.mixin.client.potion;

import com.urntt.version.potion.CarriesPotion;
import net.minecraft.client.renderer.entity.RenderPotion;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lingering potions look like themselves when they fly. */
@Mixin(RenderPotion.class)
public abstract class ThrownPotionLooksMixin {
	@Inject(method = "func_177082_d(Lnet/minecraft/entity/projectile/EntityPotion;)Lnet/minecraft/item/ItemStack;", at = @At("HEAD"),
			cancellable = true)
	private void version$item(final EntityPotion entity, final CallbackInfoReturnable<ItemStack> cir) {
		ItemStack potion = ((CarriesPotion) entity).version$potion();
		if (potion != null) {
			cir.setReturnValue(potion);
		}
	}
}
