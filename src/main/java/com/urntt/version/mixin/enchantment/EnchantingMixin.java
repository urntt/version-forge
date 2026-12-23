package com.urntt.version.mixin.enchantment;

import com.urntt.version.enchantment.NewerEnchantment;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets enchanting tables, fishing, and the equipment of mobs choose a {@link NewerEnchantment}, too. */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantingMixin {
	@Redirect(method = "mapEnchantmentData", at = @At(value = "FIELD",
			target = "Lnet/minecraft/enchantment/Enchantment;enchantmentsBookList:[Lnet/minecraft/enchantment/Enchantment;",
			opcode = Opcodes.GETSTATIC))
	private static Enchantment[] version$offerNewer() {
		return NewerEnchantment.forEnchanting(Enchantment.enchantmentsBookList);
	}
}
