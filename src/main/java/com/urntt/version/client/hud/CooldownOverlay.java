package com.urntt.version.client.hud;

import com.urntt.version.mixin.client.item.TimerAccessor;
import com.urntt.version.survival.PearlCooldown;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemEnderPearl;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

/** How long the player has to wait for {@link PearlCooldown}, over every pearl ({@code GuiGraphicsExtractor.itemCooldown}). */
public final class CooldownOverlay {
	private static final int SIZE = 16;
	/** White, half transparent. */
	private static final int COLOR = Integer.MAX_VALUE;

	private CooldownOverlay() {
	}

	/** In the state in which items leave OpenGL: without lighting and depth nothing hides what is drawn. */
	public static void draw(final ItemStack stack, final int x, final int y) {
		Minecraft client = Minecraft.getMinecraft();
		EntityPlayer player = client.thePlayer;
		if (stack == null || !(stack.getItem() instanceof ItemEnderPearl) || player == null || !PearlCooldown.applies(player)) {
			return;
		}
		float left = PearlCooldown.of(player).left(player, ((TimerAccessor) client).version$timer().renderPartialTicks);
		if (left <= 0.0F) {
			return;
		}
		int top = y + MathHelper.floor_float(SIZE * (1.0F - left));
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		Gui.drawRect(x, top, x + SIZE, top + MathHelper.ceiling_float_int(SIZE * left), COLOR);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.enableLighting();
		GlStateManager.enableDepth();
	}
}
