package com.urntt.version.mixin.client.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.client.hud.OlderPlayerList;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the list of {@link Features#TAB_LIST}. */
@Mixin(GuiPlayerTabOverlay.class)
public abstract class PlayerListMixin {
	@Shadow
	public abstract String getPlayerName(NetworkPlayerInfo player);

	@Shadow
	protected abstract void drawPing(int width, int x, int y, NetworkPlayerInfo player);

	@Inject(method = "renderPlayerlist", at = @At("HEAD"), cancellable = true)
	private void version$drawOlderList(final int screenWidth, final Scoreboard scoreboard, final ScoreObjective objective,
			final CallbackInfo ci) {
		if (VersionRules.client(Features.TAB_LIST) == GameVersion.V1_7_10) {
			OlderPlayerList.draw(screenWidth, scoreboard, objective, player -> this.getPlayerName(player),
					(width, x, y, player) -> this.drawPing(width, x, y, player));
			ci.cancel();
		}
	}
}
