package com.urntt.version.mixin.potion;

import com.urntt.version.feature.Features;
import com.urntt.version.potion.CarriesPotion;
import com.urntt.version.potion.PotionItems;
import net.minecraft.dispenser.BehaviorProjectileDispense;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#TIPPED_ARROWS}: dispensers shoot them. */
@Mixin(BehaviorProjectileDispense.class)
public abstract class DispensedArrowMixin {
	@Redirect(method = "dispenseStack", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;spawnEntityInWorld(Lnet/minecraft/entity/Entity;)Z"))
	private boolean version$tip(final World world, final Entity projectile, final IBlockSource source, final ItemStack stack) {
		if (projectile instanceof EntityArrow && PotionItems.isTippedHere(stack)) {
			ItemStack one = stack.copy();
			one.stackSize = 1;
			((CarriesPotion) projectile).version$setPotion(one);
		}
		return world.spawnEntityInWorld(projectile);
	}
}
