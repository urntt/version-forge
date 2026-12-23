package com.urntt.version.mixin.client.entity;

import com.urntt.version.client.entity.RemoteMovement;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link com.urntt.version.feature.Features#ENTITY_LERP} for other players, who follow the server with fields of their own; see {@link RemoteMovement}. */
@Mixin(EntityOtherPlayerMP.class)
public abstract class OtherPlayerPathMixin extends AbstractClientPlayer {
	@Shadow
	private int otherPlayerMPPosRotationIncrements;
	@Shadow
	private double otherPlayerMPX;
	@Shadow
	private double otherPlayerMPY;
	@Shadow
	private double otherPlayerMPZ;
	@Shadow
	private double otherPlayerMPYaw;
	@Shadow
	private double otherPlayerMPPitch;

	private OtherPlayerPathMixin(final World world, final GameProfile profile) {
		super(world, profile);
	}

	@Inject(method = "setPositionAndRotation2", at = @At("RETURN"))
	private void version$goTo(final double x, final double y, final double z, final float yaw, final float pitch, final int ticks,
			final boolean teleport, final CallbackInfo info) {
		if (RemoteMovement.of(this).goTo(this, x, y, z, yaw, pitch)) {
			this.otherPlayerMPPosRotationIncrements = 0;
		}
	}

	/** Lets vanilla move the entity to where it gets in this tick. */
	@Inject(method = "onLivingUpdate", at = @At("HEAD"))
	private void version$advance(final CallbackInfo info) {
		RemoteMovement.of(this).advance().ifPresent(place -> {
			this.otherPlayerMPX = place.x();
			this.otherPlayerMPY = place.y();
			this.otherPlayerMPZ = place.z();
			this.otherPlayerMPYaw = place.yaw();
			this.otherPlayerMPPitch = place.pitch();
			this.otherPlayerMPPosRotationIncrements = 1;
		});
	}
}
