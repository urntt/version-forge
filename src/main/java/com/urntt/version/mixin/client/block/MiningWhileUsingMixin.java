package com.urntt.version.mixin.client.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#MINING_WHILE_USING}: 1.7.10 asked neither question. */
@Mixin(Minecraft.class)
public abstract class MiningWhileUsingMixin {
	/** Stops mining, and the arm. */
	@Redirect(method = "sendClickBlockToController",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityPlayerSP;isUsingItem()Z"))
	private boolean version$stopsMining(final EntityPlayerSP player) {
		return player.isUsingItem() && !version$doesBoth();
	}

	/** Keeps the player from using an item. */
	@Redirect(method = "rightClickMouse",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/PlayerControllerMP;getIsHittingBlock()Z"))
	private boolean version$stopsUsing(final PlayerControllerMP controller) {
		return controller.getIsHittingBlock() && !version$doesBoth();
	}

	@Unique
	private static boolean version$doesBoth() {
		return VersionRules.client(Features.MINING_WHILE_USING) == GameVersion.V1_7_10;
	}
}
