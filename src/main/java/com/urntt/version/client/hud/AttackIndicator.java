package com.urntt.version.client.hud;

import com.urntt.version.VersionMod;
import com.urntt.version.combat.AttackSpeeds;
import com.urntt.version.combat.AttackStrength;
import com.urntt.version.feature.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

/** How far the player's attack has charged, below the crosshair, for {@link Features#ATTACK_COOLDOWN} ({@code Hud}). */
public final class AttackIndicator {
	private static final int SIZE = 16;
	private static final int BAR_HEIGHT = 4;
	private static final int LEFT = 8;
	private static final int BELOW = 9;
	/** A bar that is one pixel longer than what it is drawn on, so that it looks full a little earlier. */
	private static final float STEPS = 17.0F;
	/** Weapons that charge faster do not show that they are ready. */
	private static final double SHORTEST_CHARGE = 5.0;

	private AttackIndicator() {
	}

	public static void draw(final Minecraft minecraft, final int width, final int height) {
		EntityPlayer player = minecraft.thePlayer;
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
