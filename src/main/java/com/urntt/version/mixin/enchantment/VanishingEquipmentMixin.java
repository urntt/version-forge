package com.urntt.version.mixin.enchantment;

import com.urntt.version.enchantment.NewerEnchantment;
import com.urntt.version.feature.Features;
import net.minecraft.entity.EntityLiving;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#CURSES}: mobs do not drop equipment with the Curse of Vanishing. */
@Mixin(EntityLiving.class)
public abstract class VanishingEquipmentMixin {
	@Redirect(method = "dropEquipment", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/EntityLiving;getEquipmentInSlot(I)Lnet/minecraft/item/ItemStack;"))
	private ItemStack version$keep(final EntityLiving mob, final int slot) {
		ItemStack stack = mob.getEquipmentInSlot(slot);
		return NewerEnchantment.VANISHING_CURSE.level(stack, mob.worldObj) > 0 ? null : stack;
	}
}
