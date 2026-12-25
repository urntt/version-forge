package com.urntt.version.client.hud;

import com.google.common.collect.MapMaker;
import com.urntt.version.VersionMod;
import com.urntt.version.command.show.BossBar;
import com.urntt.version.feature.Features;
import com.urntt.version.network.BossBarsPayload;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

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
	private final List<Commanded> commanded = new ArrayList<>();
	private final Map<String, Progress> commandedProgress = new HashMap<>();

	/** What a server with the mod has told about the bars of its {@code /bossbar}. */
	public void onTold(final List<BossBarsPayload.Bar> bars) {
		this.commanded.clear();
		for (BossBarsPayload.Bar bar : bars) {
			this.commanded.add(new Commanded(bar, this.commandedProgress.computeIfAbsent(bar.id, unused -> new Progress())));
		}
		this.commandedProgress.keySet().retainAll(bars.stream().map(bar -> bar.id).collect(Collectors.toSet()));
	}

	public void reset() {
		this.onTold(Collections.emptyList());
	}

	/** Draws the bars, or returns false if there is no boss, but perhaps a bar that another mod has made. */
	public boolean draw() {
		int y = TOP;
		for (Entity entity : this.minecraft.theWorld.loadedEntityList) {
			if (!(entity instanceof IBossDisplayData) || entity.isDead) {
				continue;
			}
			if (this.isFull(y)) {
				break;
			}
			IBossDisplayData boss = (IBossDisplayData) entity;
			float share = this.progress.computeIfAbsent(entity, unused -> new Progress()).to(boss.getHealth() / boss.getMaxHealth());
			this.draw(boss instanceof EntityWither ? BossBar.Color.PURPLE : BossBar.Color.PINK, BossBar.Style.PROGRESS, share,
					boss.getDisplayName().getFormattedText(), y);
			y += DISTANCE;
		}
		y = this.drawCommanded(y);
		return y != TOP;
	}

	/** Draws the bars of commands below the one that 1.8.9 has for all bosses. */
	public void drawBelow() {
		boolean isBossShown = BossStatus.bossName != null && BossStatus.statusBarTime > 0;
		this.drawCommanded(isBossShown ? TOP + DISTANCE : TOP);
	}

	private int drawCommanded(final int top) {
		int y = top;
		for (Commanded bar : this.commanded) {
			if (this.isFull(y)) {
				break;
			}
			this.draw(bar.color, bar.style, bar.progress.to(bar.share), bar.name.getFormattedText(), y);
			y += DISTANCE;
		}
		return y;
	}

	private boolean isFull(final int y) {
		return y != TOP && y >= new ScaledResolution(this.minecraft).getScaledHeight() / SCREEN_PART;
	}

	private void draw(final BossBar.Color color, final BossBar.Style style, final float share, final String name, final int y) {
		int middle = new ScaledResolution(this.minecraft).getScaledWidth() / 2;
		this.drawParts(color, style, "_background", middle, y, WIDTH);
		if (share > 0.0F) {
			// All of the bar only for all of the health, but some of it for any.
			this.drawParts(color, style, "_progress", middle, y, 1 + MathHelper.floor_float(Math.min(share, 1.0F) * (WIDTH - 1)));
		}
		FontRenderer font = this.minecraft.fontRendererObj;
		font.drawStringWithShadow(name, middle - font.getStringWidth(name) / 2, y - NAME_RISE, WHITE);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.minecraft.getTextureManager().bindTexture(Gui.icons);
	}

	/** A bar, and above it what divides it. */
	private void drawParts(final BossBar.Color color, final BossBar.Style style, final String part, final int middle, final int y,
			final int width) {
		this.drawBar(color.id() + part, middle, y, width);
		if (style != BossBar.Style.PROGRESS) {
			GlStateManager.enableBlend();
			GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
			this.drawBar(style.id() + part, middle, y, width);
		}
	}

	private void drawBar(final String name, final int middle, final int y, final int width) {
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.minecraft.getTextureManager().bindTexture(
				new ResourceLocation(VersionMod.MOD_ID, "textures/gui/sprites/boss_bar/" + name + ".png"));
		Gui.drawModalRectWithCustomSizedTexture(middle - WIDTH / 2, y, 0.0F, 0.0F, width, HEIGHT, WIDTH, HEIGHT);
	}

	/** A bar of a command. */
	private static final class Commanded {
		private final IChatComponent name;
		private final BossBar.Color color;
		private final BossBar.Style style;
		private final float share;
		private final Progress progress;

		private Commanded(final BossBarsPayload.Bar bar, final Progress progress) {
			this.name = IChatComponent.Serializer.jsonToComponent(bar.name);
			this.color = bar.color;
			this.style = bar.style;
			this.share = bar.progress;
			this.progress = progress;
		}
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
