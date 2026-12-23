package com.urntt.version.mixin.client.camera;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.PosedPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#BOB_TIMING}, for the player's own view: vanilla moves how much it bobs towards the speed after the tick's
 * movement; 26.4.1 does so before it, with the speed the tick before left ({@code AbstractClientPlayer.aiStep}). A player
 * who swims, which only 26.4.1's poses allow, does not bob in either.
 */
@Mixin(EntityPlayer.class)
public abstract class ViewBobMixin extends EntityLivingBase {
	/** The speed from which on the view bobs the most. */
	@Unique
	private static final float MOST = 0.1F;
	/** How much of the way to the speed the bobbing goes each tick. */
	@Unique
	private static final float FOLLOWED_PER_TICK = 0.4F;

	@Shadow
	public float prevCameraYaw;
	@Shadow
	public float cameraYaw;

	@Unique
	private float version$speedBefore;

	private ViewBobMixin(final World world) {
		super(world);
	}

	@Inject(method = "onLivingUpdate", at = @At("HEAD"))
	private void version$rememberSpeed(final CallbackInfo info) {
		this.version$speedBefore = this.onGround && this.getHealth() > 0.0F && !((PosedPlayer) this).version$isSwimming()
				? Math.min(MOST, MathHelper.sqrt_double(this.motionX * this.motionX + this.motionZ * this.motionZ)) : 0.0F;
	}

	@Inject(method = "onLivingUpdate", at = @At("RETURN"))
	private void version$bob(final CallbackInfo info) {
		if ((Object) this instanceof EntityPlayerSP && VersionRules.client(Features.BOB_TIMING) == GameVersion.V26_4_1) {
			this.cameraYaw = this.prevCameraYaw + (this.version$speedBefore - this.prevCameraYaw) * FOLLOWED_PER_TICK;
		}
	}
}
