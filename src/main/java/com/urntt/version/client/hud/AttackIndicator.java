package com.urntt.version.client.hud;

import com.urntt.version.VersionMod;
import com.urntt.version.client.hand.Hands;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.screen.Sprites;
import com.urntt.version.combat.AttackSpeeds;
import com.urntt.version.combat.AttackStrength;
import com.urntt.version.feature.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

/**
 * How far the player's attack has charged, below the crosshair or next to the hotbar, for {@link Features#ATTACK_COOLDOWN}
 * ({@code Hud}). {@link NewerOption#ATTACK_INDICATOR} says where.
 */
public final class AttackIndicator {
	/** The values of {@link NewerOption#ATTACK_INDICATOR}; the third is off. */
	private static final int AT_CROSSHAIR = 1;
	private static final int AT_HOTBAR = 2;

	private static final int SIZE = 16;
	private static final int BAR_HEIGHT = 4;
	private static final int LEFT = 8;
	private static final int BELOW = 9;
	/** A bar that is one pixel longer than what it is drawn on, so that it looks full a little earlier. */
	private static final float STEPS = 17.0F;
	/** Weapons that charge faster do not show that they are ready. */
	private static final double SHORTEST_CHARGE = 5.0;

	private static final String HOTBAR_BACKGROUND = "hud/hotbar_attack_indicator_background";
	private static final String HOTBAR_PROGRESS = "hud/hotbar_attack_indicator_progress";
	private static final int HOTBAR_HALF = 91;
	private static final int HOTBAR_SIZE = 18;
	/** Up from the bottom of the screen, and from the end of the hotbar on its right and on its left. */
	private static final int HOTBAR_BOTTOM = 20;
	private static final int HOTBAR_RIGHT = 6;
	private static final int HOTBAR_LEFT = 22;
	private static final float HOTBAR_STEPS = 19.0F;

	private AttackIndicator() {
	}

	private static boolean isAt(final int place, final EntityPlayer player) {
		return AttackStrength.counts(player) && NewerOption.ATTACK_INDICATOR.value() == place;
	}

	/** Draws it on the side of the main hand, and fills it from the bottom. */
	public static void drawAtHotbar(final EntityPlayer player, final int width, final int height) {
		if (!isAt(AT_HOTBAR, player)) {
			return;
		}
		float strength = AttackStrength.of(player).scale(player, 0.0F);
		if (strength < 1.0F) {
			int x = width / 2 + (Hands.isLeftHanded(player) ? -HOTBAR_HALF - HOTBAR_LEFT : HOTBAR_HALF + HOTBAR_RIGHT);
			int y = height - HOTBAR_BOTTOM;
			int empty = HOTBAR_SIZE - (int) (strength * HOTBAR_STEPS);
			Sprites.draw(HOTBAR_BACKGROUND, x, y, HOTBAR_SIZE, HOTBAR_SIZE);
			Sprites.drawPart(HOTBAR_PROGRESS, x, y + empty, 0, empty, HOTBAR_SIZE, HOTBAR_SIZE - empty, HOTBAR_SIZE, HOTBAR_SIZE);
			GlStateManager.disableBlend();
		}
	}

	public static void drawAtCrosshair(final Minecraft minecraft, final int width, final int height) {
		EntityPlayer player = minecraft.thePlayer;
		if (!isAt(AT_CROSSHAIR, player)) {
			return;
		}
		float strength = AttackStrength.of(player).scale(player, 0.0F);
		int x = width / 2 - LEFT;
		int y = height / 2 + BELOW;
		if (strength < 1.0F) {
			draw(minecraft, "background", x, y, SIZE, BAR_HEIGHT);
			draw(minecraft, "progress", x, y, (int) (strength * STEPS), BAR_HEIGHT);
		} else if (isReadyFor(player, minecraft.pointedEntity)) {
			draw(minecraft, "full", x, y, SIZE, SIZE);
		}
	}

	private static boolean isReadyFor(final EntityPlayer player, final Entity target) {
		return target instanceof EntityLivingBase && target.isEntityAlive()
				&& AttackSpeeds.fullStrengthTicks(player) > SHORTEST_CHARGE;
	}

	private static void draw(final Minecraft minecraft, final String part, final int x, final int y, final int width,
			final int height) {
		minecraft.getTextureManager().bindTexture(texture(part));
		Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, Math.min(width, SIZE), height, SIZE, height);
	}

	/** The picture of {@code part}: background, progress, or full. */
	public static ResourceLocation texture(final String part) {
		return new ResourceLocation(VersionMod.MOD_ID, "textures/gui/sprites/hud/crosshair_attack_indicator_" + part + ".png");
	}
}
