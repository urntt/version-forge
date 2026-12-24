package com.urntt.version.client.potion;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumParticleTypes;

/** Single particles of potions in a color of the mod's choice. */
final class PotionParticles {
	/** As far as 26.4.1 shows them ({@code ClientLevel.doAddParticle}). */
	private static final double RANGE = 32.0;
	/** The numbers of the option's choices. */
	private static final int DECREASED = 1;
	private static final int MINIMAL = 2;
	private static final Random RANDOM = new Random();

	private PotionParticles() {
	}

	/** @param isImportant whether a few are shown even with the fewest particles */
	static void show(final double x, final double y, final double z, final int color, final boolean isImportant) {
		Minecraft minecraft = Minecraft.getMinecraft();
		Entity viewer = minecraft.getRenderViewEntity();
		if (viewer == null || viewer.getDistanceSq(x, y, z) > RANGE * RANGE || !isShown(minecraft.gameSettings.particleSetting, isImportant)) {
			return;
		}
		// Vanilla would take the color for a speed, too.
		EntityFX particle = minecraft.effectRenderer.spawnEffectParticle(EnumParticleTypes.SPELL_MOB.getParticleID(), x, y, z, 0.0, 0.0, 0.0);
		if (particle != null) {
			particle.setRBGColorF((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F);
		}
	}

	private static boolean isShown(final int option, final boolean isImportant) {
		int amount = option;
		if (isImportant && amount == MINIMAL && RANDOM.nextInt(10) == 0) {
			amount = DECREASED;
		}
		return amount != MINIMAL && (amount != DECREASED || RANDOM.nextInt(3) != 0);
	}
}
