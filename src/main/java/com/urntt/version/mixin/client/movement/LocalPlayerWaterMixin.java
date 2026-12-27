package com.urntt.version.mixin.client.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.entity.EntityPlayerSP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#WATER_DESCEND}: the sneak key pulls down in water ({@code LocalPlayer.aiStep}, {@code LivingEntity.goDownInWater}). */
@Mixin(EntityPlayerSP.class)
public abstract class LocalPlayerWaterMixin {
	/** As much as the jump key pulls up. */
	@Unique
	private static final double version$PULL = 0.04F;

	/** After the keys are read, and before the player moves. */
	@Inject(method = "onLivingUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/AbstractClientPlayer;onLivingUpdate()V"))
	private void version$descend(final CallbackInfo ci) {
		EntityPlayerSP self = (EntityPlayerSP) (Object) this;
		if (self.movementInput.sneak && self.isInWater() && !self.capabilities.isFlying
				&& VersionRules.client(Features.WATER_DESCEND) == GameVersion.V26_4_1) {
			self.motionY -= version$PULL;
		}
	}
}
