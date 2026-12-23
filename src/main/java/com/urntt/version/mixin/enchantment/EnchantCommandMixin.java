package com.urntt.version.mixin.enchantment;

import com.urntt.version.enchantment.NewerEnchantment;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.command.CommandEnchant;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@code /enchant} does not know a {@link NewerEnchantment} whose feature follows 1.8.9. */
@Mixin(CommandEnchant.class)
public abstract class EnchantCommandMixin {
	@Redirect(method = "processCommand", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/enchantment/Enchantment;getEnchantmentByLocation(Ljava/lang/String;)Lnet/minecraft/enchantment/Enchantment;"))
	private Enchantment version$findByName(final String name) {
		Enchantment enchantment = Enchantment.getEnchantmentByLocation(name);
		return NewerEnchantment.exists(enchantment) ? enchantment : null;
	}

	/** The one that the command is about, not those that the item has. */
	@Redirect(method = "processCommand", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/enchantment/Enchantment;getEnchantmentById(I)Lnet/minecraft/enchantment/Enchantment;"))
	private Enchantment version$findById(final int id) {
		Enchantment enchantment = Enchantment.getEnchantmentById(id);
		return NewerEnchantment.exists(enchantment) ? enchantment : null;
	}

	@Redirect(method = "addTabCompletionOptions", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/enchantment/Enchantment;func_181077_c()Ljava/util/Set;"))
	private Set<ResourceLocation> version$listNames() {
		return Enchantment.func_181077_c().stream()
				.filter(name -> NewerEnchantment.exists(Enchantment.getEnchantmentByLocation(name.toString())))
				.collect(Collectors.toSet());
	}
}
