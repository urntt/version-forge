package com.urntt.version.client.hud;

import com.google.common.collect.MapMaker;
import com.urntt.version.VersionMod;
import com.urntt.version.feature.Features;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

/**
 * {@link Features#BOSS_BARS}: a bar for every boss, one below the other, as in 26.4.1 ({@code BossHealthOverlay}). A server
 * of 26.4.1 tells its players about its bosses; 1.8.9's client knows the bosses in the world itself.
 */
public final class BossBars {
	private static final int WIDTH = 182;
	private static final int HEIGHT = 5;
	private static final int TOP = 12;
	private static final int DISTANCE = 19;
	private static final int NAME_RISE = 9;
	/** No bar starts below this part of the screen. */
	private static final int SCREEN_PART = 3;
	private static final int WHITE = 0xFFFFFF;

	private final Minecraft minecraft = Minecraft.getMinecraft();
	/** By identity, because entities of different worlds equal each other when they have the same id. */
	private final Map<Entity, Progress> progress = new MapMaker().weakKeys().makeMap();

	/** Draws the bars, or returns false if there is no boss, but perhaps a bar that another mod has made. */
	public boolean draw() {
		ScaledResolution screen = new ScaledResolution(this.minecraft);
		FontRenderer font = this.minecraft.fontRendererObj;
		int middle = screen.getScaledWidth() / 2;
		int y = TOP;
		for (Entity entity : this.minecraft.theWorld.loadedEntityList) {
			if (!(entity instanceof IBossDisplayData) || entity.isDead) {
				continue;
			}
			if (y != TOP && y >= screen.getScaledHeight() / SCREEN_PART) {
				break;
			}
			IBossDisplayData boss = (IBossDisplayData) entity;
			float share = this.progress.computeIfAbsent(entity, unused -> new Progress()).to(boss.getHealth() / boss.getMaxHealth());
			String color = boss instanceof EntityWither ? "purple" : "pink";
			this.drawBar(color + "_background", middle, y, WIDTH);
			if (share > 0.0F) {
				// All of the bar only for all of the health, but some of it for any.
				this.drawBar(color + "_progress", middle, y, 1 + MathHelper.floor_float(Math.min(share, 1.0F) * (WIDTH - 1)));
			}
			String name = boss.getDisplayName().getFormattedText();
			font.drawStringWithShadow(name, middle - font.getStringWidth(name) / 2, y - NAME_RISE, WHITE);
			y += DISTANCE;
		}
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.minecraft.getTextureManager().bindTexture(Gui.icons);
		return y != TOP;
	}

	private void drawBar(final String name, final int middle, final int y, final int width) {
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.minecraft.getTextureManager().bindTexture(
				new ResourceLocation(VersionMod.MOD_ID, "textures/gui/sprites/boss_bar/" + name + ".png"));
		Gui.drawModalRectWithCustomSizedTexture(middle - WIDTH / 2, y, 0.0F, 0.0F, width, HEIGHT, WIDTH, HEIGHT);
	}

	/** The part of a bar that is full, which takes a moment to follow the boss's health. */
	private static final class Progress {
		private static final float MILLIS = 100.0F;

		private float start = Float.NaN;
		private float target;
		private long time;

		private float to(final float share) {
			if (Float.isNaN(this.start)) {
				this.start = share;
				this.target = share;
			}
			long now = Minecraft.getSystemTime();
			float current = this.start + (this.target - this.start) * Math.min((now - this.time) / MILLIS, 1.0F);
			if (share != this.target) {
				this.start = current;
				this.target = share;
				this.time = now;
			}
			return current;
		}
	}
}
