package com.urntt.version.mixin.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.FluidContact;
import com.urntt.version.movement.PlayerPose;
import com.urntt.version.movement.PosedPlayer;
import com.urntt.version.water.Waterlogging;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@link Features#SNEAK_EYE}, {@link Features#SNEAK_BOX}, and {@link Features#POSES} on both sides: the server for its own
 * players, which decides what blocks and attacks touch, and the client for all players it knows.
 *
 * <p>In 1.8.9, a player is always 0.6 x 1.8, and sneaking only lowers the eyes from 1.62 by 0.08. In 26.4.1, the pose at the
 * end of each tick ({@code Player.updatePlayerPose}) decides about both: 1.5 with the eyes at 1.27 while crouching, and 0.6
 * with the eyes at 0.4 while swimming. A pose that does not fit gives way to a lower one.
 */
@Mixin(EntityPlayer.class)
public abstract class PlayerPoseMixin extends EntityLivingBase implements PosedPlayer {
	private static final float WIDTH = 0.6F;
	private static final float STANDING_HEIGHT = 1.8F;
	private static final float CROUCHING_HEIGHT = 1.5F;
	private static final float SWIMMING_HEIGHT = 0.6F;
	private static final float CROUCHING_EYES = 1.27F;
	private static final float SWIMMING_EYES = 0.4F;
	/** How far sneaking lowers the eyes in vanilla. */
	private static final float VANILLA_LOWERING = 0.08F;
	/** How much smaller the box is that has to fit. */
	private static final double MARGIN = 1.0E-7;
	private static final float SWIM_STEP = 0.09F;

	@Shadow
	public PlayerCapabilities capabilities;
	/** Added by Forge. */
	@Shadow(remap = false)
	public float eyeHeight;

	@Unique
	private PlayerPose version$pose = PlayerPose.STANDING;
	@Unique
	private boolean version$swimming;
	@Unique
	private boolean version$eyesInWater;
	@Unique
	private boolean version$eyesWereInWater;
	@Unique
	private float version$swimAmount;
	@Unique
	private float version$swimAmountBefore;

	private PlayerPoseMixin(final World world) {
		super(world);
	}

	@Shadow
	public abstract boolean isPlayerSleeping();

	@Shadow
	public abstract boolean isSpectator();

	/** Added by Forge. */
	@Shadow(remap = false)
	public abstract float getDefaultEyeHeight();

	@Override
	public PlayerPose version$pose() {
		return this.version$pose;
	}

	@Override
	public boolean version$isSwimming() {
		return this.version$swimming && !this.capabilities.isFlying && !this.isSpectator();
	}

	@Override
	public boolean version$isCrawling() {
		return this.version$pose == PlayerPose.SWIMMING && !this.isInWater();
	}

	@Override
	public boolean version$isKeptFromStanding() {
		return this.version$changesPoses() && !this.isPlayerSleeping() && !this.version$fits(PlayerPose.STANDING);
	}

	@Override
	public boolean version$canCrouch() {
		return !this.version$changesPoses() || this.version$fits(PlayerPose.CROUCHING);
	}

	@Override
	public float version$swimAmount(final float partialTicks) {
		return this.version$swimAmountBefore + (this.version$swimAmount - this.version$swimAmountBefore) * partialTicks;
	}

	@Override
	public boolean version$areEyesInWater() {
		return this.version$eyesInWater;
	}

	@Override
	public boolean version$wereEyesInWater() {
		return this.version$eyesWereInWater;
	}

	/** {@code Entity.updateSwimming}: only a player whose eyes are under water starts to swim. */
	@Override
	public void version$updateSwimming() {
		this.version$eyesWereInWater = this.version$eyesInWater;
		this.version$eyesInWater = this.isInWater() && FluidContact.areEyesInWater(this);
		this.version$swimming = this.version$isNewer(Features.POSES) && !this.capabilities.isFlying && !this.isRiding() && this.isSprinting()
				&& this.isInWater() && (this.version$swimming || this.version$eyesInWater
						&& Waterlogging.fluidAt(this.worldObj, new BlockPos(this.posX, this.posY, this.posZ)).getBlock().getMaterial() == Material.water);
		this.version$swimAmountBefore = this.version$swimAmount;
		float step = this.version$pose == PlayerPose.SWIMMING ? SWIM_STEP : -SWIM_STEP;
		this.version$swimAmount = Math.max(0.0F, Math.min(1.0F, this.version$swimAmount + step));
	}

	@Inject(method = "onUpdate", at = @At("RETURN"))
	private void version$updatePose(final CallbackInfo ci) {
		// Vanilla gives sleeping and dead players a small box of their own.
		if (this.isPlayerSleeping() || !this.isEntityAlive()) {
			this.version$pose = PlayerPose.STANDING;
			return;
		}
		if (!this.version$changesPoses()) {
			this.version$pose = this.version$wantedPose();
		} else if (this.version$fits(PlayerPose.SWIMMING)) {
			PlayerPose pose = this.version$wantedPose();
			if (!this.isSpectator() && !this.isRiding() && !this.version$fits(pose)) {
				pose = this.version$fits(PlayerPose.CROUCHING) ? PlayerPose.CROUCHING : PlayerPose.SWIMMING;
			}
			this.version$pose = pose == PlayerPose.SWIMMING && !this.version$isNewer(Features.POSES) ? PlayerPose.STANDING : pose;
		}
		this.setSize(WIDTH, this.version$height(this.version$pose));
	}

	@Inject(method = "getEyeHeight", at = @At("RETURN"), cancellable = true)
	private void version$lowerEyes(final CallbackInfoReturnable<Float> cir) {
		if (this.isPlayerSleeping()) {
			return;
		}
		if (this.version$pose == PlayerPose.SWIMMING) {
			cir.setReturnValue(SWIMMING_EYES);
			return;
		}
		boolean crouching = this.version$pose == PlayerPose.CROUCHING;
		switch (VersionRules.version(Features.SNEAK_EYE, this)) {
			case V26_4_1:
				cir.setReturnValue(crouching ? this.eyeHeight - (this.getDefaultEyeHeight() - CROUCHING_EYES) : this.eyeHeight);
				break;
			case V1_7_10:
				// Only the client lowered its own player's eyes; the server never learned of it.
				if (!this.worldObj.isRemote) {
					cir.setReturnValue(this.eyeHeight);
					break;
				}
				// fall through
			default:
				if (crouching && !this.isSneaking()) {
					cir.setReturnValue(this.eyeHeight - VANILLA_LOWERING);
				}
		}
	}

	/** View bobbing follows the walking player on the ground, but not one that swims along it. */
	@Redirect(method = "onLivingUpdate", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/EntityPlayer;onGround:Z",
			opcode = Opcodes.GETFIELD, ordinal = 0))
	private boolean version$bobOnGround(final EntityPlayer self) {
		return self.onGround && !this.version$isSwimming();
	}

	@Unique
	private PlayerPose version$wantedPose() {
		if (this.version$isSwimming()) {
			return PlayerPose.SWIMMING;
		}
		return this.isSneaking() && !this.capabilities.isFlying ? PlayerPose.CROUCHING : PlayerPose.STANDING;
	}

	@Unique
	private float version$height(final PlayerPose pose) {
		switch (pose) {
			case SWIMMING:
				return SWIMMING_HEIGHT;
			case CROUCHING:
				return this.version$isNewer(Features.SNEAK_BOX) ? CROUCHING_HEIGHT : STANDING_HEIGHT;
			default:
				return STANDING_HEIGHT;
		}
	}

	@Unique
	private boolean version$fits(final PlayerPose pose) {
		double side = WIDTH / 2.0;
		AxisAlignedBB box = new AxisAlignedBB(this.posX - side, this.posY, this.posZ - side, this.posX + side,
				this.posY + this.version$height(pose), this.posZ + side);
		return this.worldObj.getCollidingBoundingBoxes(this, box.contract(MARGIN, MARGIN, MARGIN)).isEmpty();
	}

	/** Whether any pose has another box than the only one of 1.8.9. */
	@Unique
	private boolean version$changesPoses() {
		return this.version$isNewer(Features.SNEAK_BOX) || this.version$isNewer(Features.POSES);
	}

	@Unique
	private boolean version$isNewer(final Feature feature) {
		return VersionRules.version(feature, this) == GameVersion.V26_4_1;
	}
}
