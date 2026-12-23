package com.urntt.version.client.block;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.MobSpawnerBaseLogic;

/** Draws the mob in a spawner as {@link com.urntt.version.feature.Features#SPAWNER_MOB}'s newer version. */
public final class SpawnerMob {
	private static final float MIDDLE = 0.4F;
	private static final float DOWN = 0.2F;
	private static final float TILT = -30.0F;
	private static final float SCALE = 0.53125F;
	/** How far the mob turns for each step that the spawner counts. */
	private static final float DEGREES = 10.0F;

	private SpawnerMob() {
	}

	/** With the origin in the middle of the spawner's bottom, and the spawner's corner at {@code x}, {@code y}, and {@code z}. */
	public static void draw(final MobSpawnerBaseLogic spawner, final double x, final double y, final double z, final float partialTicks) {
		Entity mob = spawner.func_180612_a(spawner.getSpawnerWorld());
		if (mob == null) {
			return;
		}
		double turn = spawner.getPrevMobRotation() + (spawner.getMobRotation() - spawner.getPrevMobRotation()) * partialTicks;
		// Mobs of more than a block shrink to fit.
		float scale = SCALE / Math.max(1.0F, Math.max(mob.width, mob.height));
		GlStateManager.translate(0.0F, MIDDLE, 0.0F);
		GlStateManager.rotate((float) turn * DEGREES, 0.0F, 1.0F, 0.0F);
		GlStateManager.translate(0.0F, -DOWN, 0.0F);
		GlStateManager.rotate(TILT, 1.0F, 0.0F, 0.0F);
		GlStateManager.scale(scale, scale, scale);
		mob.setLocationAndAngles(x, y, z, 0.0F, 0.0F);
		Minecraft.getMinecraft().getRenderManager().renderEntityWithPosYaw(mob, 0.0, 0.0, 0.0, 0.0F, partialTicks);
	}
}
