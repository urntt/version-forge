package com.urntt.version.mixin.combat;

import com.urntt.version.combat.AttackStrength;
import com.urntt.version.hand.Offhand;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.C0APacketAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Any swing of a player's main arm makes their {@link AttackStrength} start over. */
@Mixin(NetHandlerPlayServer.class)
public abstract class SwingPacketMixin {
	@Shadow
	public EntityPlayerMP playerEntity;

	/** On the server's thread, unlike the start of the method. */
	@Inject(method = "handleAnimation",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayerMP;swingItem()V"))
	private void version$swing(final C0APacketAnimation packet, final CallbackInfo info) {
		if (!Offhand.isActing(this.playerEntity)) {
			AttackStrength.of(this.playerEntity).swing();
		}
	}
}
