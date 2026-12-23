package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.ItemUses;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.item.EntityItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The drop key, which only tells the server, see {@link ItemUses}. */
@Mixin(EntityPlayerSP.class)
public abstract class DropKeyMixin {
	@Inject(method = "dropOneItem", at = @At("HEAD"))
	private void version$dropHeldItem(final boolean all, final CallbackInfoReturnable<EntityItem> cir) {
		EntityPlayerSP player = (EntityPlayerSP) (Object) this;
		ItemUses.drop(player, player.getHeldItem());
	}
}
