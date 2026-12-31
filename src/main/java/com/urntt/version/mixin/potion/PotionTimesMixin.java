package com.urntt.version.mixin.potion;

import com.urntt.version.potion.PotionTimes;
import java.util.List;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link PotionTimes}, for potions whose effects come from their number and not from their data. */
@Mixin(ItemPotion.class)
public abstract class PotionTimesMixin {
	/** What makes vanilla read the effects from the data. */
	@Unique
	private static final String version$OWN_EFFECTS = "CustomPotionEffects";
	@Unique
	private static final int version$LIST = 9;

	@Inject(method = "getEffects(Lnet/minecraft/item/ItemStack;)Ljava/util/List;", at = @At("RETURN"), cancellable = true)
	private void version$timesOfStack(final ItemStack stack, final CallbackInfoReturnable<List<PotionEffect>> cir) {
		if (!stack.hasTagCompound() || !stack.getTagCompound().hasKey(version$OWN_EFFECTS, version$LIST)) {
			cir.setReturnValue(PotionTimes.of(stack.getMetadata(), cir.getReturnValue()));
		}
	}

	@Inject(method = "getEffects(I)Ljava/util/List;", at = @At("RETURN"), cancellable = true)
	private void version$timesOfNumber(final int number, final CallbackInfoReturnable<List<PotionEffect>> cir) {
		cir.setReturnValue(PotionTimes.of(number, cir.getReturnValue()));
	}
}
