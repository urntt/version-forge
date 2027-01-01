package com.urntt.version.mixin.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#BODY_TURN}: how a player's body follows their head. Mobs and armor stands have rules of their own in both versions. */
@Mixin(EntityLivingBase.class)
public abstract class BodyTurnMixin extends Entity {
	@Unique
	private static final float version$FOLLOWS = 0.3F;
	/** How far the head turns before the body has to come along. */
	@Unique
	private static final float version$FARTHEST = 50.0F;
	@Unique
	private static final float version$FARTHEST_BLOCKING = 15.0F;
	@Unique
	private static final float version$SIDEWAYS = 90.0F;
	/** From which angle between them and their way on people walk backwards, and what counts as walking, squared. */
	@Unique
	private static final float version$BACKWARDS = 95.0F;
	@Unique
	private static final float version$WALKS = 0.0025000002F;

	@Shadow
	public float renderYawOffset;

	private BodyTurnMixin(final World world) {
		super(world);
	}

	/** Vanilla lets the head turn by 75 degrees, and beyond 50 it moves the body a fifth of the way in each tick. */
	@Inject(method = "updateDistance", at = @At("HEAD"), cancellable = true)
	private void version$turnBody(final float target, final float step, final CallbackInfoReturnable<Float> info) {
		if (!this.worldObj.isRemote || VersionRules.client(Features.BODY_TURN) != GameVersion.V26_4_1) {
			return;
		}
		this.renderYawOffset += MathHelper.wrapAngleTo180_float(version$target(target) - this.renderYawOffset) * version$FOLLOWS;
		float ahead = MathHelper.wrapAngleTo180_float(this.rotationYaw - this.renderYawOffset);
		boolean isBlocking = (Object) this instanceof EntityPlayer && ((EntityPlayer) (Object) this).isBlocking();
		float farthest = isBlocking ? version$FARTHEST_BLOCKING : version$FARTHEST;
		this.renderYawOffset += ahead - MathHelper.clamp_float(ahead, -farthest, farthest);
		info.setReturnValue(ahead < -version$SIDEWAYS || ahead >= version$SIDEWAYS ? -step : step);
	}

	/** Vanilla turns the bodies of those who walk backwards to where they go, as far as their heads allow. */
	@Unique
	private float version$target(final float target) {
		double x = this.posX - this.prevPosX;
		double z = this.posZ - this.prevPosZ;
		boolean isWalking = (float) (x * x + z * z) > version$WALKS;
		return isWalking && Math.abs(MathHelper.wrapAngleTo180_float(this.rotationYaw - target)) > version$BACKWARDS ? target - 180.0F : target;
	}
}
