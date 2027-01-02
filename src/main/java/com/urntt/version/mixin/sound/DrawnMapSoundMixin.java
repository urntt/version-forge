package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemEmptyMap;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: an empty map that is filled. */
@Mixin(ItemEmptyMap.class)
public abstract class DrawnMapSoundMixin {
	@Inject(method = "onItemRightClick", at = @At("HEAD"))
	private void version$soundDrawing(final ItemStack stack, final World world, final EntityPlayer player, final CallbackInfoReturnable<ItemStack> cir) {
		MoreSounds.play(player, "ui.cartography_table.take_result");
	}
}
