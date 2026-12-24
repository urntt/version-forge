package com.urntt.version.mixin.client.boat;

import com.urntt.version.client.boat.OwnBoat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whoever rows {@link OwnBoat} has no hand free for clicks ({@code LocalPlayer.isHandsBusy}). */
@Mixin(Minecraft.class)
public abstract class OarHandsMixin {
	/** How long vanilla waits between two clicks of a held key. */
	@Unique
	private static final int version$CLICK_DELAY = 4;

	@Shadow
	public PlayerControllerMP playerController;
	@Shadow
	private int rightClickDelayTimer;

	@Inject(method = "clickMouse", at = @At("HEAD"), cancellable = true)
	private void version$rowInsteadOfAttacking(final CallbackInfo ci) {
		if (OwnBoat.isRowing()) {
			ci.cancel();
		}
	}

	@Inject(method = "rightClickMouse", at = @At("HEAD"), cancellable = true)
	private void version$rowInsteadOfUsing(final CallbackInfo ci) {
		if (OwnBoat.isRowing()) {
			if (!this.playerController.getIsHittingBlock()) {
				this.rightClickDelayTimer = version$CLICK_DELAY;
			}
			ci.cancel();
		}
	}
}
