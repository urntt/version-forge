package com.urntt.version.mixin.client.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.gui.GuiIngame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#BOSS_BARS}. Forge's HUD still tells other mods about the bar, and lets them hide it. */
@Mixin(GuiIngame.class)
public abstract class BossBarMixin {
	@Inject(method = "renderBossHealth", at = @At("HEAD"), cancellable = true)
	private void version$drawAllBars(final CallbackInfo ci) {
		if (VersionRules.client(Features.BOSS_BARS) == GameVersion.V26_4_1 && ClientProxy.bossBars().draw()) {
			ci.cancel();
		}
	}

	/** {@link Features#DISPLAY_COMMANDS}: the bars that a server has made by commands. */
	@Inject(method = "renderBossHealth", at = @At("RETURN"))
	private void version$drawCommandedBars(final CallbackInfo ci) {
		if (VersionRules.client(Features.BOSS_BARS) != GameVersion.V26_4_1) {
			ClientProxy.bossBars().drawBelow();
		}
	}
}
