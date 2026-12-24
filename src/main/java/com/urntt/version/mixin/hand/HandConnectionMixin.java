package com.urntt.version.mixin.hand;

import com.urntt.version.hand.HandConnection;
import com.urntt.version.hand.HeldBackSlots;
import com.urntt.version.hand.Offhand;
import com.urntt.version.network.HandsPayload;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What a client has to know about the {@link Offhand}, and what it may do with its slot. */
@Mixin(NetHandlerPlayServer.class)
public abstract class HandConnectionMixin implements HandConnection {
	@Shadow
	public EntityPlayerMP playerEntity;
	@Unique
	private final HeldBackSlots version$heldBack = new HeldBackSlots();
	@Unique
	private HandsPayload version$toldHands;

	@Override
	public void version$holdBackChanges() {
		this.version$heldBack.holdBackChanges(this.playerEntity);
	}

	@Override
	public void version$sendHeldBack() {
		this.version$heldBack.send(this.playerEntity);
	}

	@Override
	public HandsPayload version$toldHands() {
		return this.version$toldHands;
	}

	@Override
	public void version$setToldHands(final HandsPayload hands) {
		this.version$toldHands = hands;
	}

	@Inject(method = "sendPacket", at = @At("HEAD"), cancellable = true)
	private void version$holdBackSlots(final Packet<?> packet, final CallbackInfo info) {
		if (this.version$heldBack.holdsBack(this.playerEntity, packet)) {
			info.cancel();
		}
	}

	/** In creative mode, the client decides what is in the slots up to this one after the hotbar's first. */
	@Redirect(method = "processCreativeInventoryAction",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/InventoryPlayer;getHotbarSize()I"))
	private int version$allowOffhand() {
		return InventoryPlayer.getHotbarSize() + (Offhand.applies(this.playerEntity) ? 1 : 0);
	}
}
