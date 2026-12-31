package com.urntt.version.mixin.client.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.client.movement.MovedPlayer;
import com.urntt.version.client.movement.SneakingInput;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.PosedPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.potion.Potion;
import net.minecraft.util.MovementInput;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * When the local player starts and stops sprinting. Vanilla's {@code onLivingUpdate} ends a sprint after 600 ticks; takes a
 * press of forward, that is, an input that reaches 0.8 after its slowdowns, on the ground and not right after sneaking, as a
 * tap of a double tap; starts sprinting while the sprint key is held; and stops it when the input is below 0.8, at any wall,
 * or when the player is hungry. The newer rules are those of {@code LocalPlayer.aiStep} in 26.4.1.
 *
 * <ul>
 *   <li>{@link Features#SPRINT_LIMIT}: no sprint ends by itself.</li>
 *   <li>{@link Features#SPRINT_START}: a press counts in the air too, only the key itself makes it, and walking backward or
 *       sneaking forgets the first one. In 1.7.10, sneaking did not matter, so letting go of it with forward held raised the
 *       input like a press.</li>
 *   <li>{@link NewerOption#SPRINT_WINDOW}: how soon the second press has to follow.</li>
 *   <li>{@link Features#SPRINT_SLOW_INPUT}: any forward input keeps a sprint going.</li>
 *   <li>{@link Features#SPRINT_WALLS}: a wall that only turns the player a little aside does not stop them.</li>
 *   <li>{@link Features#SPRINT_BLIND_WATER}: blindness and water that does not reach the eyes stop a sprint, and water keeps
 *       it from starting, as blindness does in vanilla too.</li>
 *   <li>{@link Features#POSES}: a swimming player keeps sprinting along walls, and sprints under water while sneaking too.</li>
 * </ul>
 */
@Mixin(EntityPlayerSP.class)
public abstract class LocalPlayerSprintMixin {
	private static final String FORWARD = "Lnet/minecraft/util/MovementInput;moveForward:F";
	/** The forward input from which on 26.4.1 counts the forward key as held. */
	private static final float FORWARD_INPUT = 1.0E-5F;
	/** How long a sprint lasts in vanilla, in ticks. */
	private static final int SPRINT_TICKS = 600;

	@Shadow
	public MovementInput movementInput;
	@Shadow
	public int sprintingTicksLeft;
	@Shadow
	protected int sprintToggleTimer;
	@Shadow
	protected Minecraft mc;

	@Inject(method = "onLivingUpdate", at = @At("HEAD"))
	private void version$keepSprinting(final CallbackInfo ci) {
		if (this.sprintingTicksLeft > 0 && version$isNewer(Features.SPRINT_LIMIT)) {
			this.sprintingTicksLeft = SPRINT_TICKS;
		}
	}

	/** Runs while the input still is that of the tick before. */
	@Inject(method = "onLivingUpdate",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/util/MovementInput;updatePlayerMoveState()V"))
	private void version$forgetTap(final CallbackInfo ci) {
		if (version$isNewer(Features.SPRINT_START)
				&& (this.movementInput.sneak || this.mc.gameSettings.keyBindBack.isKeyDown())) {
			this.sprintToggleTimer = 0;
		}
	}

	/**
	 * Whether no press counts in this tick. In vanilla none does right after a tick with the sneak key, because letting go of
	 * the key ends its slowdown and so raises the input. With 26.4.1's slowdown, that happens a tick later.
	 */
	@Redirect(method = "onLivingUpdate",
			at = @At(value = "FIELD", target = "Lnet/minecraft/util/MovementInput;sneak:Z", opcode = Opcodes.GETFIELD, ordinal = 0))
	private boolean version$ignorePress(final MovementInput input) {
		switch (VersionRules.client(Features.SPRINT_START)) {
			case V1_7_10:
				return false;
			case V26_4_1:
				return input.sneak && !((EntityPlayerSP) (Object) this).capabilities.isFlying;
			default:
				return input.sneak || input instanceof SneakingInput && ((SneakingInput) input).version$isSlowedBySneaking();
		}
	}

	/** The forward input of the tick before; a press is a change from below 0.8. */
	@Redirect(method = "onLivingUpdate", at = @At(value = "FIELD", target = FORWARD, opcode = Opcodes.GETFIELD, ordinal = 0))
	private float version$forwardBefore(final MovementInput input) {
		return version$isNewer(Features.SPRINT_START) ? version$forwardKey(input) : input.moveForward;
	}

	@Redirect(method = "onLivingUpdate",
			at = @At(value = "FIELD", target = "Lnet/minecraft/client/entity/EntityPlayerSP;onGround:Z", opcode = Opcodes.GETFIELD, ordinal = 0))
	private boolean version$tapInAir(final EntityPlayerSP self) {
		return self.onGround || version$isNewer(Features.SPRINT_START);
	}

	/** How many ticks the second tap may take; the same number further down is for flying. */
	@ModifyConstant(method = "onLivingUpdate", constant = @Constant(intValue = 7, ordinal = 0))
	private int version$sprintWindow(final int ticks) {
		return NewerOption.SPRINT_WINDOW.value();
	}

	/** Vanilla only asks for blindness where a sprint could start. */
	@Redirect(method = "onLivingUpdate",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityPlayerSP;isPotionActive(Lnet/minecraft/potion/Potion;)Z"))
	private boolean version$keepFromSprinting(final EntityPlayerSP self, final Potion potion) {
		return self.isPotionActive(potion) || potion == Potion.blindness && this.version$isInShallowWater();
	}

	/** The forward input that has to be at least 0.8 for a sprint to start: under water, crouching does not matter in 26.4.1. */
	@Redirect(method = "onLivingUpdate", at = @At(value = "FIELD", target = FORWARD, opcode = Opcodes.GETFIELD, ordinal = 2))
	private float version$forwardToStart(final MovementInput input) {
		return version$isNewer(Features.POSES) && ((PosedPlayer) this).version$areEyesInWater()
				? version$forwardKey(input) : input.moveForward;
	}

	/** The same for a sprint that starts with the sprint key. */
	@Redirect(method = "onLivingUpdate", at = @At(value = "FIELD", target = FORWARD, opcode = Opcodes.GETFIELD, ordinal = 3))
	private float version$forwardToStartWithKey(final MovementInput input) {
		return this.version$forwardToStart(input);
	}

	/** The forward input that has to be at least 0.8 for a sprint to go on. Swimmers stop only once they neither move, stand, nor sneak. */
	@Redirect(method = "onLivingUpdate", at = @At(value = "FIELD", target = FORWARD, opcode = Opcodes.GETFIELD, ordinal = 4))
	private float version$forwardToGoOn(final MovementInput input) {
		if (this.version$swims()) {
			return input.sneak || ((EntityPlayerSP) (Object) this).onGround ? 1.0F : version$forwardKey(input);
		}
		return version$isNewer(Features.SPRINT_SLOW_INPUT) ? version$forwardKey(input) : input.moveForward;
	}

	/** Whether something besides the input and hunger stops a sprint; only a wall does in vanilla. */
	@Redirect(method = "onLivingUpdate", at = @At(value = "FIELD",
			target = "Lnet/minecraft/client/entity/EntityPlayerSP;isCollidedHorizontally:Z", opcode = Opcodes.GETFIELD))
	private boolean version$stopSprinting(final EntityPlayerSP self) {
		boolean wall = self.isCollidedHorizontally && !(version$isNewer(Features.SPRINT_WALLS) && ((MovedPlayer) self).version$onlyBrushesWall());
		return (this.version$swims() ? !self.isInWater() : wall || this.version$isInShallowWater())
				|| self.isPotionActive(Potion.blindness) && version$isNewer(Features.SPRINT_BLIND_WATER);
	}

	/** Whether the player is in water that keeps them from sprinting, which vanilla does not know. */
	@Unique
	private boolean version$isInShallowWater() {
		EntityPlayerSP self = (EntityPlayerSP) (Object) this;
		return version$isNewer(Features.SPRINT_BLIND_WATER) && self.isInWater() && !((PosedPlayer) this).version$wereEyesInWater()
				&& !self.capabilities.isFlying;
	}

	@Unique
	private boolean version$swims() {
		return ((PosedPlayer) this).version$isSwimming();
	}

	/** 1 while the forward key moves the player, however slowly, and the input itself otherwise. */
	@Unique
	private static float version$forwardKey(final MovementInput input) {
		return input.moveForward > FORWARD_INPUT ? 1.0F : input.moveForward;
	}

	@Unique
	private static boolean version$isNewer(final Feature feature) {
		return VersionRules.client(feature) == GameVersion.V26_4_1;
	}
}
