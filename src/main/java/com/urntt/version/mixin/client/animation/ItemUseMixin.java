package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.ItemUses;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Right clicks in the air and on entities, see {@link ItemUses}. */
@Mixin(PlayerControllerMP.class)
public abstract class ItemUseMixin {
	@Inject(method = "sendUseItem", at = @At("HEAD"))
	private void version$startUse(final EntityPlayer player, final World world, final ItemStack item,
			final CallbackInfoReturnable<Boolean> cir) {
		ItemUses.start(player);
	}

	@Inject(method = "sendUseItem", at = @At("RETURN"), cancellable = true)
	private void version$finishUse(final EntityPlayer player, final World world, final ItemStack item,
			final CallbackInfoReturnable<Boolean> cir) {
		cir.setReturnValue(ItemUses.finish(player, item, cir.getReturnValueZ()));
	}

	@Inject(method = "interactWithEntitySendPacket", at = @At("RETURN"))
	private void version$swingAtEntity(final EntityPlayer player, final Entity target, final CallbackInfoReturnable<Boolean> cir) {
		ItemUses.swingAt(player, target, cir.getReturnValueZ());
	}

	/** Only armor stands care where they are clicked. */
	@Inject(method = "isPlayerRightClickingOnEntity", at = @At("RETURN"))
	private void version$swingAtPoint(final EntityPlayer player, final Entity target, final MovingObjectPosition point,
			final CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) {
			ItemUses.swingAt(player, target, true);
		}
	}
}
