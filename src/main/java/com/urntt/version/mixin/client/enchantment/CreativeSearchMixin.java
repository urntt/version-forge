package com.urntt.version.mixin.client.enchantment;

import com.urntt.version.enchantment.NewerEnchantment;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.enchantment.Enchantment;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The search of the creative inventory finds books of every {@link NewerEnchantment}, too. */
@Mixin(GuiContainerCreative.class)
public abstract class CreativeSearchMixin {
	@Redirect(method = "updateFilteredItems", at = @At(value = "FIELD",
			target = "Lnet/minecraft/enchantment/Enchantment;enchantmentsBookList:[Lnet/minecraft/enchantment/Enchantment;",
			opcode = Opcodes.GETSTATIC))
	private Enchantment[] version$listNewer() {
		return NewerEnchantment.forCreative(Enchantment.enchantmentsBookList);
	}
}
