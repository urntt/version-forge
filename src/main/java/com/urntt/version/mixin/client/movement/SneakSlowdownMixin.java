package com.urntt.version.mixin.client.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.client.movement.SneakingInput;
import com.urntt.version.enchantment.SwiftSneak;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.PosedPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MovementInput;
import net.minecraft.util.MovementInputFromOptions;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#SNEAK_SLOWDOWN}: vanilla slows the input exactly while the sneak key is held. 26.4.1 slows that of a player
 * who crouches, which it decides before it reads the keys ({@code LocalPlayer.aiStep}), so by the key of the tick before,
 * and nobody crouches while flying, riding, or swimming.
 */
@Mixin(MovementInputFromOptions.class)
public abstract class SneakSlowdownMixin extends MovementInput implements SneakingInput {
	@Unique
	private boolean version$sneakedBefore;
	@Unique
	private boolean version$slowedBySneaking;

	@Override
	public boolean version$isSlowedBySneaking() {
		return this.version$slowedBySneaking;
	}

	@Inject(method = "updatePlayerMoveState", at = @At("HEAD"))
	private void version$rememberSneaking(final CallbackInfo ci) {
		this.version$sneakedBefore = this.sneak;
	}

	@Redirect(method = "updatePlayerMoveState", at = @At(value = "FIELD",
			target = "Lnet/minecraft/util/MovementInputFromOptions;sneak:Z", opcode = Opcodes.GETFIELD))
	private boolean version$isSlow(final MovementInputFromOptions input) {
		EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
		if (player == null) {
			this.version$slowedBySneaking = input.sneak;
			return input.sneak;
		}
		PosedPlayer posed = (PosedPlayer) player;
		boolean canCrouch = !player.capabilities.isFlying && !posed.version$isSwimming() && !player.isRiding() && posed.version$canCrouch();
		boolean newer = VersionRules.client(Features.SNEAK_SLOWDOWN) == GameVersion.V26_4_1;
		// Whoever has no room to stand or even to crouch stays slow with either version, which could not happen in 1.8.9.
		this.version$slowedBySneaking = (newer ? canCrouch && this.version$sneakedBefore : input.sneak)
				|| canCrouch && posed.version$isKeptFromStanding() || posed.version$isCrawling();
		return this.version$slowedBySneaking;
	}

	/** With {@link Features#WALKER_ENCHANTS}, leggings may let the player sneak faster. */
	@ModifyConstant(method = "updatePlayerMoveState", constant = @Constant(doubleValue = 0.3))
	private double version$sneakSwiftly(final double vanilla) {
		return SwiftSneak.speed(Minecraft.getMinecraft().thePlayer, vanilla);
	}
}
