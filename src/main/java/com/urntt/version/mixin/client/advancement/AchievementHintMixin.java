package com.urntt.version.mixin.client.advancement;

import com.urntt.version.client.ClientProxy;
import net.minecraft.client.gui.achievement.GuiAchievement;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.stats.Achievement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The hint to open the inventory stays until the player gets that achievement, which no longer happens with advancements. */
@Mixin(NetHandlerPlayClient.class)
abstract class AchievementHintMixin {
	@Redirect(method = "handleStatistics",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/achievement/GuiAchievement;displayUnformattedAchievement(Lnet/minecraft/stats/Achievement;)V"))
	private void version$hintWithoutAdvancements(final GuiAchievement messages, final Achievement achievement) {
		if (!ClientProxy.advancements().isOn()) {
			messages.displayUnformattedAchievement(achievement);
		}
	}
}
