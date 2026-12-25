package com.urntt.version.mixin.client.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.client.movement.MovedPlayer;
import com.urntt.version.effect.NewerEffect;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.FluidContact;
import com.urntt.version.movement.FluidSinker;
import com.urntt.version.movement.PosedPlayer;
import com.urntt.version.water.Waterlogging;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.BlockPos;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * How the local player moves in fluids, against {@code EntityLivingBase.moveEntityWithHeading}, which has a part for water and
 * one for lava, and {@code onLivingUpdate}, where the jump key makes a player swim up or jump. In 26.4.1 that is {@code
 * LivingEntity.travelInWater}, {@code travelInLava}, {@code jumpOutOfFluid}, and {@code aiStep}.
 *
 * <ul>
 *   <li>{@link Features#WATER_SINKING}: a sixteenth of the gravity pulls the player down, and none while sprinting.</li>
 *   <li>{@link Features#WATER_SPRINT_DRAG}: water slows a sprinting player less.</li>
 *   <li>{@link Features#WATER_LADDER}: walking into a ladder climbs in water too.</li>
 *   <li>{@link Features#FLUID_JUMP}: a player who stands in shallow fluid jumps.</li>
 *   <li>{@link Features#FLUID_LEDGE}: a wall only lifts a player who holds jump or swims.</li>
 *   <li>{@link Features#LAVA_MOVEMENT}: shallow lava slows a player's way up and down less.</li>
 *   <li>{@link Features#POSES}: a swimming player moves up and down with the way they look.</li>
 * </ul>
 */
@Mixin(EntityLivingBase.class)
public abstract class FluidMovementMixin implements FluidSinker {
	private static final String MOVE = "Lnet/minecraft/entity/EntityLivingBase;moveEntity(DDD)V";
	private static final float SPRINT_DRAG = 0.9F;
	/** How much of the older sinking a sixteenth of the gravity is, 0.005 of 0.02 per tick. */
	private static final double SINKING_PART = 0.25;
	private static final double SLOWEST_SINKING = 0.003;
	private static final double CLIMBING = 0.2;
	private static final double SHALLOW_LAVA_DRAG = 0.8F;
	/** How much of the way to the look's vertical part the speed goes in each tick, when that points steeply down and otherwise. */
	private static final double DIVING = 0.085;
	private static final double SWIMMING = 0.06;
	private static final double STEEP_LOOK = -0.2;
	/** Where above the feet there has to be fluid for a swimming player to rise. */
	private static final double SURFACE_HEIGHT = 0.9;

	@Shadow
	protected boolean isJumping;

	/** Whether the lava was shallow before the movement of this tick. */
	@Unique
	private boolean version$inShallowLava;

	/** {@code Player.travel}: a swimming player rises and sinks with the way they look, but not out of the water without jumping. */
	@Inject(method = "moveEntityWithHeading", at = @At("HEAD"))
	private void version$swim(final float strafe, final float forward, final CallbackInfo ci) {
		EntityLivingBase self = this.version$self();
		if (!(this instanceof MovedPlayer) || self.isRiding() || !version$swims(self)) {
			return;
		}
		double look = self.getLookVec().yCoord;
		BlockPos above = new BlockPos(self.posX, self.posY + SURFACE_HEIGHT, self.posZ);
		if (look <= 0.0 || this.isJumping || Waterlogging.fluidAt(self.worldObj, above).getBlock().getMaterial().isLiquid()) {
			self.motionY += (look - self.motionY) * (look < STEEP_LOOK ? DIVING : SWIMMING);
		}
	}

	@ModifyConstant(method = "moveEntityWithHeading", constant = @Constant(floatValue = 0.8F))
	private float version$waterDrag(final float drag) {
		return this.version$isNewer(Features.WATER_SPRINT_DRAG) && this.version$self().isSprinting() ? SPRINT_DRAG : drag;
	}

	@Override
	public double version$sinkInWater(final double sinking) {
		return this.version$isNewer(Features.WATER_SINKING) ? this.version$sink(sinking) : sinking;
	}

	/** Even a player who falls slowly never quite comes to rest ({@code LivingEntity.getFluidFallingAdjustedMovement}). */
	@Inject(method = "moveEntityWithHeading", at = @At(value = "FIELD", ordinal = 0,
			target = "Lnet/minecraft/entity/EntityLivingBase;isCollidedHorizontally:Z", opcode = Opcodes.GETFIELD),
			slice = @Slice(from = @At(value = "INVOKE", target = MOVE, ordinal = 2)))
	private void version$drift(final float strafe, final float forward, final CallbackInfo ci) {
		EntityLivingBase self = this.version$self();
		if (this.version$isNewer(Features.WATER_SINKING) && NewerEffect.fluidGravity(self) < 1.0 && !self.isSprinting()
				&& self.motionY > -SLOWEST_SINKING) {
			self.motionY = -SLOWEST_SINKING;
		}
	}

	@Inject(method = "moveEntityWithHeading", at = @At(value = "INVOKE", target = MOVE, ordinal = 2, shift = At.Shift.AFTER))
	private void version$climbInWater(final float strafe, final float forward, final CallbackInfo ci) {
		EntityLivingBase self = this.version$self();
		if (this.version$isNewer(Features.WATER_LADDER) && self.isCollidedHorizontally && self.isOnLadder()) {
			self.motionY = CLIMBING;
		}
	}

	/** The walls that lift the player out of lava and out of water, but not the one that makes them climb a ladder. */
	@Redirect(method = "moveEntityWithHeading", at = @At(value = "FIELD",
			target = "Lnet/minecraft/entity/EntityLivingBase;isCollidedHorizontally:Z", opcode = Opcodes.GETFIELD),
			slice = @Slice(from = @At(value = "INVOKE", target = MOVE, ordinal = 1)))
	private boolean version$leaveFluid(final EntityLivingBase self) {
		return self.isCollidedHorizontally
				&& (this.isJumping || version$swims(self) || !this.version$isNewer(Features.FLUID_LEDGE));
	}

	@Inject(method = "moveEntityWithHeading", at = @At(value = "INVOKE", target = MOVE, ordinal = 1))
	private void version$measureLava(final float strafe, final float forward, final CallbackInfo ci) {
		this.version$inShallowLava = this.version$isNewer(Features.LAVA_MOVEMENT)
				&& FluidContact.of(this.version$self(), Material.lava).isShallow();
	}

	/** The second of the three factors, which slows the way up and down. */
	@ModifyConstant(method = "moveEntityWithHeading", constant = @Constant(doubleValue = 0.5, ordinal = 1))
	private double version$lavaDrag(final double drag) {
		return this.version$inShallowLava ? SHALLOW_LAVA_DRAG : drag;
	}

	@Override
	public double version$sinkInLava(final double sinking) {
		return this.version$inShallowLava ? sinking + this.version$sink(sinking) : sinking;
	}

	@Redirect(method = "onLivingUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;isInWater()Z"))
	private boolean version$swimUpInWater(final EntityLivingBase self) {
		return self.isInWater() && !this.version$canJumpIn(Material.water);
	}

	@Redirect(method = "onLivingUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;isInLava()Z"))
	private boolean version$swimUpInLava(final EntityLivingBase self) {
		return self.isInLava() && !this.version$canJumpIn(Material.lava);
	}

	@Unique
	private boolean version$canJumpIn(final Material fluid) {
		EntityLivingBase self = this.version$self();
		return this.version$isNewer(Features.FLUID_JUMP) && self.onGround && FluidContact.of(self, fluid).isShallow();
	}

	@Unique
	private double version$sink(final double older) {
		return this.version$self().isSprinting() ? 0.0 : older * SINKING_PART;
	}

	@Unique
	private static boolean version$swims(final EntityLivingBase self) {
		return self instanceof PosedPlayer && ((PosedPlayer) self).version$isSwimming();
	}

	@Unique
	private EntityLivingBase version$self() {
		return (EntityLivingBase) (Object) this;
	}

	@Unique
	private boolean version$isNewer(final Feature feature) {
		return this instanceof MovedPlayer && VersionRules.client(feature) == GameVersion.V26_4_1;
	}
}
