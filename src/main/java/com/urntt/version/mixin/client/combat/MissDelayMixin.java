package com.urntt.version.mixin.client.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.combat.AttackStrength;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.util.MovingObjectPosition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#MISS_DELAY}: after a click that hits nothing, vanilla ignores the attack key for a while. 1.7.10 only did
 * so without any target or when the block was already gone.
 */
@Mixin(Minecraft.class)
public abstract class MissDelayMixin {
	@Shadow
	public MovingObjectPosition objectMouseOver;
	@Shadow
	public EntityPlayerSP thePlayer;

	/** Not reached by clicks that are ignored. A miss also makes the attack charge again. */
	@Inject(method = "clickMouse",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityPlayerSP;swingItem()V", shift = At.Shift.AFTER))
	private void version$missed(final CallbackInfo info) {
		if (this.objectMouseOver != null && this.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.MISS) {
			AttackStrength.of(this.thePlayer).reset();
		}
	}

	/** The second question for the game mode is the one after a miss. */
	@Redirect(method = "clickMouse",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/PlayerControllerMP;isNotCreative()Z", ordinal = 1))
	private boolean version$delaysAfterMiss(final PlayerControllerMP controller) {
		return controller.isNotCreative() && !(this.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.MISS
				&& VersionRules.client(Features.MISS_DELAY) == GameVersion.V1_7_10);
	}
}
