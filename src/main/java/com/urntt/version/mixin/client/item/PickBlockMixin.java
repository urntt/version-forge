package com.urntt.version.mixin.client.item;

import com.urntt.version.client.item.InventorySwaps;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Where the player picks what they look at, see {@link InventorySwaps#pick}. */
@Mixin(Minecraft.class)
public abstract class PickBlockMixin {
	@Redirect(method = "middleClickMouse", at = @At(value = "INVOKE", remap = false, target =
			"Lnet/minecraftforge/common/ForgeHooks;onPickBlock(Lnet/minecraft/util/MovingObjectPosition;Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/world/World;)Z"))
	private boolean version$pick(final MovingObjectPosition target, final EntityPlayer player, final World world) {
		return !InventorySwaps.pick(target, player, world) && ForgeHooks.onPickBlock(target, player, world);
	}
}
