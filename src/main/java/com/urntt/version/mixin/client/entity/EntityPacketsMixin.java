package com.urntt.version.mixin.client.entity;

import com.urntt.version.client.entity.RemoteMovement;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(NetHandlerPlayClient.class)
public abstract class EntityPacketsMixin {
	@Redirect(method = {"handleEntityMovement", "handleEntityTeleport"},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;setPositionAndRotation2(DDDFFIZ)V"))
	private void version$follow(final Entity entity, final double x, final double y, final double z, final float yaw, final float pitch,
			final int ticks, final boolean teleport) {
		RemoteMovement.of(entity).follow(entity, x, y, z, yaw, pitch, ticks, teleport);
	}
}
