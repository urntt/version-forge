package com.urntt.version.mixin.client.hand;

import com.urntt.version.client.hand.Hands;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.S04PacketEntityEquipment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Takes what the offhand of another player holds from a newer server with urntt/version. 1.8.9 ignores entities that it does not know. */
@Mixin(NetHandlerPlayClient.class)
public abstract class ReceivedOffhandMixin {
	@Inject(method = "handleEntityEquipment", at = @At("RETURN"))
	private void version$holdInOffhand(final S04PacketEntityEquipment packet, final CallbackInfo info) {
		Hands.onHeld(packet.getEntityID(), packet.getItemStack());
	}
}
