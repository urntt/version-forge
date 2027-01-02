package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: a fishing line that is pulled in. */
@Mixin(ItemFishingRod.class)
public abstract class FishingSoundMixin {
	@Inject(method = "onItemRightClick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/projectile/EntityFishHook;handleHookRetraction()I"))
	private void version$soundRetrieving(final ItemStack stack, final World world, final EntityPlayer player, final CallbackInfoReturnable<ItemStack> cir) {
		MoreSounds.play(player, "entity.fishing_bobber.retrieve", 1.0F, 0.4F / (world.rand.nextFloat() * 0.4F + 0.8F));
	}
}
