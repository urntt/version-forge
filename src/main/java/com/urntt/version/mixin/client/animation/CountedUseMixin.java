package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.ItemUses;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Uses that the game counts, and items that the local player drops from a screen, see {@link ItemUses}. */
@Mixin(EntityPlayer.class)
public abstract class CountedUseMixin {
	@Inject(method = "triggerAchievement", at = @At("HEAD"))
	private void version$countUse(final StatBase stat, final CallbackInfo ci) {
		ItemUses.count((EntityPlayer) (Object) this);
	}

	@Inject(method = "dropItem(Lnet/minecraft/item/ItemStack;ZZ)Lnet/minecraft/entity/item/EntityItem;", at = @At("HEAD"))
	private void version$dropFromScreen(final ItemStack item, final boolean spread, final boolean named,
			final CallbackInfoReturnable<EntityItem> cir) {
		ItemUses.drop((EntityPlayer) (Object) this, item);
	}
}
