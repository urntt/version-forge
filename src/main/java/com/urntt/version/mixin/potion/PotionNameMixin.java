package com.urntt.version.mixin.potion;

import com.urntt.version.potion.PotionItems;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lingering potions are not called splash potions. */
@Mixin(ItemPotion.class)
public abstract class PotionNameMixin {
	@Unique
	private static final String version$LINGERING = "potion.version.lingering";

	/** With another item than a bottle of water, the first text is what the name starts with. */
	@Redirect(method = "getItemStackDisplayName", at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/util/StatCollector;translateToLocal(Ljava/lang/String;)Ljava/lang/String;"))
	private String version$name(final String splash, final ItemStack stack) {
		return StatCollector.translateToLocal(PotionItems.lingersHere(stack) ? version$LINGERING : splash);
	}
}
