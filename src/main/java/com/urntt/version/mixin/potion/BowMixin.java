package com.urntt.version.mixin.potion;

import com.urntt.version.feature.Features;
import com.urntt.version.potion.CarriesPotion;
import com.urntt.version.potion.PotionItems;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#TIPPED_ARROWS}: bows shoot them, and Infinity does not spare them. */
@Mixin(ItemBow.class)
public abstract class BowMixin {
	/** The first question is for Infinity. */
	@Redirect(method = "onPlayerStoppedUsing", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/enchantment/EnchantmentHelper;getEnchantmentLevel(ILnet/minecraft/item/ItemStack;)I"))
	private int version$useUp(final int infinity, final ItemStack asked, final ItemStack bow, final World world, final EntityPlayer player,
			final int timeLeft) {
		return PotionItems.isTippedHere(PotionItems.ammunition(player)) ? 0 : EnchantmentHelper.getEnchantmentLevel(infinity, asked);
	}

	/** Before vanilla takes the arrow away. */
	@Redirect(method = "onPlayerStoppedUsing", at = @At(value = "NEW", target = "net/minecraft/entity/projectile/EntityArrow"))
	private EntityArrow version$tip(final World world, final EntityLivingBase shooter, final float speed, final ItemStack bow,
			final World sameWorld, final EntityPlayer player, final int timeLeft) {
		EntityArrow arrow = new EntityArrow(world, shooter, speed);
		ItemStack ammunition = PotionItems.ammunition(player);
		if (PotionItems.isTippedHere(ammunition)) {
			ItemStack one = ammunition.copy();
			one.stackSize = 1;
			((CarriesPotion) arrow).version$setPotion(one);
		}
		return arrow;
	}
}
