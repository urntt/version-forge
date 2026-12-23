package com.urntt.version.mixin.effect;

import com.urntt.version.effect.NewerEffect;
import com.urntt.version.network.VersionNetworking;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S1DPacketEntityEffect;
import net.minecraft.network.play.server.S1EPacketRemoveEntityEffect;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What a player's connection has to know of a {@link NewerEffect}. */
@Mixin(NetHandlerPlayServer.class)
public abstract class EffectConnectionMixin {
	@Shadow
	public EntityPlayerMP playerEntity;

	/** Nobody is kicked for levitating ({@code ServerGamePacketListenerImpl.handleMovePlayer}). */
	@Redirect(method = "processPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;isFlightAllowed()Z"))
	private boolean version$mayFloat(final MinecraftServer server) {
		return server.isFlightAllowed() || NewerEffect.LEVITATION.isActive(this.playerEntity);
	}

	/** Clients without the mod would crash. */
	@Inject(method = "sendPacket", at = @At("HEAD"), cancellable = true)
	private void version$keepUnknownEffects(final Packet<?> packet, final CallbackInfo ci) {
		boolean isNewer = packet instanceof S1DPacketEntityEffect
				&& NewerEffect.isNewer(((EffectPacketAccessor) packet).version$getEffect() & 0xFF)
				|| packet instanceof S1EPacketRemoveEntityEffect
				&& NewerEffect.isNewer(((EffectEndPacketAccessor) packet).version$getEffect());
		if (isNewer && !VersionNetworking.hasMod(this.playerEntity)) {
			ci.cancel();
		}
	}
}
