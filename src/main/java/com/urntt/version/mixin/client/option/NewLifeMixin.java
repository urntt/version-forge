package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.ToggledKeys;
import net.minecraft.client.entity.EntityPlayerSP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells {@link ToggledKeys} when the player respawns. */
@Mixin(EntityPlayerSP.class)
public abstract class NewLifeMixin {
	@Inject(method = "respawnPlayer", at = @At("RETURN"))
	private void version$releaseKeys(final CallbackInfo ci) {
		ToggledKeys.reset();
	}
}
