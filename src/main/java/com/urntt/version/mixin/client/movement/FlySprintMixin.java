package com.urntt.version.mixin.client.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#FLY_SPRINT}, for the local player: vanilla doubles the flying speed while sprinting, 1.7.10 did not. */
@Mixin(EntityPlayer.class)
public abstract class FlySprintMixin {
	@Redirect(method = "moveEntityWithHeading",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;isSprinting()Z"))
	private boolean version$doublesSpeed(final EntityPlayer self) {
		return self.isSprinting()
				&& !(self instanceof EntityPlayerSP && VersionRules.client(Features.FLY_SPRINT) == GameVersion.V1_7_10);
	}
}
