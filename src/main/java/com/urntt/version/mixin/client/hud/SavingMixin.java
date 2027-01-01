package com.urntt.version.mixin.client.hud;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells {@link Features#SAVING_INDICATOR} when the server of the player's own world saves it. */
@Mixin(MinecraftServer.class)
public abstract class SavingMixin {
	@Inject(method = "saveAllWorlds", at = @At("HEAD"))
	private void version$beginSaving(final boolean isSilent, final CallbackInfo ci) {
		ClientProxy.savingIndicator().onBegin();
	}

	@Inject(method = "saveAllWorlds", at = @At("RETURN"))
	private void version$endSaving(final boolean isSilent, final CallbackInfo ci) {
		ClientProxy.savingIndicator().onEnd();
	}
}
