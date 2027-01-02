package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemGlassBottle;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: bottles that are filled with water. */
@Mixin(ItemGlassBottle.class)
public abstract class BottleSoundMixin {
	@Inject(method = "onItemRightClick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/player/EntityPlayer;triggerAchievement(Lnet/minecraft/stats/StatBase;)V"))
	private void version$soundFilling(final ItemStack stack, final World world, final EntityPlayer player, final CallbackInfoReturnable<ItemStack> cir) {
		MoreSounds.playBy(player, MoreSounds.BOTTLE_FILL);
	}
}
