package com.urntt.version.mixin.hand;

import com.urntt.version.hand.HandConnection;
import com.urntt.version.hand.Offhand;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The key that swaps the hands also swaps a slot with the {@link Offhand}, with the number of its slot as the button. */
@Mixin(Container.class)
public abstract class WindowSwapMixin {
	@Shadow
	protected List<ICrafting> crafters;
	@Shadow
	private int dragEvent;

	@Inject(method = "slotClick", at = @At("HEAD"), cancellable = true)
	private void version$swapWithOffhand(final int slot, final int button, final int mode, final EntityPlayer player,
			final CallbackInfoReturnable<ItemStack> cir) {
		if (mode == Offhand.SWAP_MODE && button == Offhand.SLOT && this.dragEvent == 0) {
			Offhand.swapWithSlot(player, (Container) (Object) this, slot);
			cir.setReturnValue(null);
		}
	}

	/** The items of both hands have changed places while the player acts with the offhand, which clients should not see. */
	@Inject(method = "detectAndSendChanges", at = @At("HEAD"), cancellable = true)
	private void version$waitForHands(final CallbackInfo info) {
		for (ICrafting crafter : this.crafters) {
			if (crafter instanceof EntityPlayerMP && Offhand.isActing((EntityPlayerMP) crafter)
					&& ((EntityPlayerMP) crafter).playerNetServerHandler != null) {
				((HandConnection) ((EntityPlayerMP) crafter).playerNetServerHandler).version$holdBackChanges();
				info.cancel();
			}
		}
	}
}
