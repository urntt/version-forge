package com.urntt.version.client.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.client.option.TextBackground;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

/**
 * {@link Features#SAVING_INDICATOR}: a text in the bottom right corner, in front of screens, too, that appears while the
 * player's own world is saved and disappears afterwards, as in 26.4.1 ({@code Hud}).
 */
public final class SavingIndicator {
	public static final String TEXT_KEY = "hud.version.saving";
	/** How far it goes towards being there or not in each tick. */
	private static final float STEP = 0.2F;
	private static final int DISTANCE = 5;
	private static final int WHITE = 0xFFFFFF;
	private static final int OPAQUE = 255;
	private static final int ALPHA_SHIFT = 24;
	/** The game draws a text that is fainter than this as if it were not faint at all. */
	private static final int FAINTEST = 4;

	private final Minecraft minecraft = Minecraft.getMinecraft();
	/** The server saves in a thread of its own. */
	private volatile boolean isSaving;
	/** Whether a save has begun since the last tick, as most of them take less than one. */
	private volatile boolean hasBegun;
	private float strength;
	private float lastStrength;

	/** The server of the player's own world begins to save it. */
	public void onBegin() {
		this.isSaving = true;
		this.hasBegun = true;
	}

	/** It has saved the world. */
	public void onEnd() {
		this.isSaving = false;
	}

	@SubscribeEvent
	public void onClientTick(final TickEvent.ClientTickEvent event) {
		if (event.phase == TickEvent.Phase.END) {
			boolean saves = this.isSaving || this.hasBegun;
			this.hasBegun = false;
			this.lastStrength = this.strength;
			this.strength += ((saves ? 1.0F : 0.0F) - this.strength) * STEP;
		}
	}

	@SubscribeEvent
	public void onFrameDrawn(final TickEvent.RenderTickEvent event) {
		if (event.phase == TickEvent.Phase.END && this.minecraft.theWorld != null
				&& VersionRules.client(Features.SAVING_INDICATOR) == GameVersion.V26_4_1) {
			int alpha = (int) (OPAQUE * (this.lastStrength + (this.strength - this.lastStrength) * event.renderTickTime));
			if (alpha >= FAINTEST) {
				this.draw(alpha);
			}
		}
	}

	private void draw(final int alpha) {
		ScaledResolution screen = new ScaledResolution(this.minecraft);
		FontRenderer font = this.minecraft.fontRendererObj;
		String text = I18n.format(TEXT_KEY);
		this.minecraft.entityRenderer.setupOverlayRendering();
		// Screens with items leave it on.
		GlStateManager.disableLighting();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		int x = screen.getScaledWidth() - font.getStringWidth(text) - DISTANCE;
		int y = screen.getScaledHeight() - font.FONT_HEIGHT - DISTANCE;
		int color = alpha << ALPHA_SHIFT | WHITE;
		TextBackground.draw(font, text, x, y, color);
		font.drawStringWithShadow(text, x, y, color);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}
}
