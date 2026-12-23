package com.urntt.version.mixin.client.entity;

import com.urntt.version.client.entity.RemoteMovement;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link com.urntt.version.feature.Features#ENTITY_LERP} for mobs; see {@link RemoteMovement}. */
@Mixin(EntityLivingBase.class)
public abstract class MobPathMixin extends Entity {
	@Shadow
	protected int newPosRotationIncrements;
	@Shadow
	protected double newPosX;
	@Shadow
	protected double newPosY;
	@Shadow
	protected double newPosZ;
	@Shadow
	protected double newRotationYaw;
	@Shadow
	protected double newRotationPitch;

	private MobPathMixin(final World world) {
		super(world);
	}

	@Inject(method = "setPositionAndRotation2", at = @At("RETURN"))
	private void version$goTo(final double x, final double y, final double z, final float yaw, final float pitch, final int ticks,
			final boolean teleport, final CallbackInfo info) {
		if (RemoteMovement.of(this).goTo(this, x, y, z, yaw, pitch)) {
			this.newPosRotationIncrements = 0;
		}
	}

	/** Lets vanilla move the entity to where it gets in this tick. */
	@Inject(method = "onLivingUpdate", at = @At("HEAD"))
	private void version$advance(final CallbackInfo info) {
		RemoteMovement.of(this).advance().ifPresent(place -> {
			this.newPosX = place.x();
			this.newPosY = place.y();
			this.newPosZ = place.z();
			this.newRotationYaw = place.yaw();
			this.newRotationPitch = place.pitch();
			this.newPosRotationIncrements = 1;
		});
	}
}
