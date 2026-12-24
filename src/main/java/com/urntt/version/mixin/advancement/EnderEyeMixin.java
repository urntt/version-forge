package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.AdvancementEvents;
import net.minecraft.entity.item.EntityEnderEye;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemEnderEye;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Tells who throws an eye of ender, and where the stronghold is. */
@Mixin(ItemEnderEye.class)
public abstract class EnderEyeMixin {
	@Redirect(method = "onItemRightClick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/item/EntityEnderEye;moveTowards(Lnet/minecraft/util/BlockPos;)V"))
	private void version$noticeEye(final EntityEnderEye eye, final BlockPos stronghold, final ItemStack stack, final World world,
			final EntityPlayer player) {
		eye.moveTowards(stronghold);
		AdvancementEvents.throwEye(player, stronghold);
	}
}
