package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.NauseaOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.potion.Potion;
import net.minecraftforge.client.GuiIngameForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Draws {@link NauseaOverlay} where Forge's HUD leaves out the overlay of a portal because the player has nausea. */
@Mixin(GuiIngameForge.class)
public abstract class NauseaOverlayMixin {
	@Shadow(remap = false)
	private ScaledResolution res;

	@Redirect(method = "renderGameOverlay", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/entity/EntityPlayerSP;isPotionActive(Lnet/minecraft/potion/Potion;)Z"))
	private boolean version$drawNausea(final EntityPlayerSP player, final Potion nausea, final float partialTicks) {
		boolean isNauseous = player.isPotionActive(nausea);
		if (isNauseous) {
			NauseaOverlay.draw(Minecraft.getMinecraft(), player, this.res, partialTicks);
		}
		return isNauseous;
	}
}
