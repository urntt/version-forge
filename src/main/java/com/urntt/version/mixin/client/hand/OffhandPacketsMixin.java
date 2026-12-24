package com.urntt.version.mixin.client.hand;

import com.urntt.version.client.hand.OwnHands;
import com.urntt.version.hand.Offhand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S2FPacketSetSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What the client and the server say to each other about the {@link Offhand}. */
@Mixin(NetHandlerPlayClient.class)
public abstract class OffhandPacketsMixin {
	@Shadow
	private Minecraft gameController;

	@ModifyVariable(method = "addToSendQueue", at = @At("HEAD"), argsOnly = true)
	private Packet<?> version$nameHand(final Packet<?> packet) {
		return OwnHands.nameHand(packet);
	}

	/** Like the hotbar's slots, that of the offhand is always the player's own, no matter which screen is open. */
	@Inject(method = "handleSetSlot", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/network/PacketThreadUtil;checkThreadAndEnqueue(Lnet/minecraft/network/Packet;"
					+ "Lnet/minecraft/network/INetHandler;Lnet/minecraft/util/IThreadListener;)V"))
	private void version$setOffhand(final S2FPacketSetSlot packet, final CallbackInfo info) {
		if (packet.func_149175_c() == 0 && packet.func_149173_d() == Offhand.WINDOW_SLOT) {
			this.gameController.thePlayer.inventoryContainer.putStackInSlot(Offhand.WINDOW_SLOT, packet.func_149174_e());
			info.cancel();
		}
	}

	/** The server only says that the player opens the book in the hand. */
	@Redirect(method = "handleCustomPayload", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/entity/EntityPlayerSP;getCurrentEquippedItem()Lnet/minecraft/item/ItemStack;"))
	private ItemStack version$getBook(final EntityPlayerSP player) {
		return Offhand.held(player, Items.written_book);
	}
}
