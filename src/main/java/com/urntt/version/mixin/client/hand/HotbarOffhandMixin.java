package com.urntt.version.mixin.client.hand;

import com.urntt.version.client.hand.OffhandDisplay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The offhand next to the hotbar. */
@Mixin(GuiIngame.class)
public abstract class HotbarOffhandMixin {
	@Shadow
	@Final
	protected Minecraft mc;

	@Shadow
	protected abstract void renderHotbarItem(int slot, int x, int y, float partialTicks, EntityPlayer player);

	/** After the frames of the hotbar. */
	@Inject(method = "renderTooltip",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;enableRescaleNormal()V"))
	private void version$drawFrame(final ScaledResolution window, final float partialTicks, final CallbackInfo info) {
		OffhandDisplay.drawFrame((EntityPlayer) this.mc.getRenderViewEntity(), window.getScaledWidth(), window.getScaledHeight());
	}

	/** After the items of the hotbar. */
	@Inject(method = "renderTooltip",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderHelper;disableStandardItemLighting()V"))
	private void version$drawItem(final ScaledResolution window, final float partialTicks, final CallbackInfo info) {
		EntityPlayer player = (EntityPlayer) this.mc.getRenderViewEntity();
		OffhandDisplay.drawItem(player, window.getScaledWidth(), window.getScaledHeight(),
				(slot, x, y) -> this.renderHotbarItem(slot, x, y, partialTicks, player));
	}
}
