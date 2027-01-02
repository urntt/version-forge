package com.urntt.version.client.fog;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.world.WorldHeights;
import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;

/**
 * What 1.7.10 had at the bottom of the world: {@link Features#VOID_FOG}, which closes in on whoever is down there without
 * light from the sky ({@code EntityRenderer.setupFog}), and {@link Features#VOID_PARTICLES}, gray specks in the lowest blocks
 * ({@code WorldClient.doVoidFogParticles}). 1.8 removed both.
 */
public final class VoidFog {
	/** Less than this hides nothing. */
	private static final float CLEAR = 1.0F;
	private static final float SKY_LIGHTS = 16.0F;
	private static final double ADDED_HEIGHT = 4.0;
	private static final double HEIGHTS = 32.0;
	private static final float LONGEST = 100.0F;
	private static final float SHORTEST = 5.0F;
	/** What part of its height an entity looked for the light at. */
	private static final double LIGHT_HEIGHT = 0.66;
	/** 1.7.10's own player was where the eyes are, all others where the feet are. */
	private static final double OWN_EYES = 1.62;

	private static final int TRIES = 1000;
	private static final int REACH = 16;
	private static final int HIGHEST = 8;

	private VoidFog() {
	}

	/**
	 * How far the player sees through it.
	 *
	 * @param distance how far they see without it
	 */
	static float end(final World world, final Entity viewer, final float distance, final float partialTicks) {
		if (VersionRules.client(Features.VOID_FOG) != GameVersion.V1_7_10 || !isIn(world) || seesThrough(viewer)) {
			return distance;
		}
		double y = viewer.prevPosY + (viewer.posY - viewer.prevPosY) * partialTicks + addedHeight(viewer);
		float visible = (float) (skyLight(world, viewer) / SKY_LIGHTS + (y - WorldHeights.bottom(world) + ADDED_HEIGHT) / HEIGHTS);
		if (visible >= CLEAR) {
			return distance;
		}
		visible = Math.max(visible, 0.0F);
		return Math.min(distance, Math.max(LONGEST * visible * visible, SHORTEST));
	}

	/** After vanilla's search for blocks around the player that show something, which takes place in each tick. */
	public static void addParticles(final World world, final Random random) {
		if (VersionRules.client(Features.VOID_PARTICLES) != GameVersion.V1_7_10 || !isIn(world)) {
			return;
		}
		Entity player = Minecraft.getMinecraft().thePlayer;
		int bottom = WorldHeights.bottom(world);
		int x = MathHelper.floor_double(player.posX);
		int y = MathHelper.floor_double(player.posY + OWN_EYES);
		int z = MathHelper.floor_double(player.posZ);
		if (y - REACH >= bottom + HIGHEST) {
			return;
		}
		for (int i = 0; i < TRIES; i++) {
			BlockPos pos = new BlockPos(x + around(random), y + around(random), z + around(random));
			if (world.getBlockState(pos).getBlock().getMaterial() == Material.air && random.nextInt(HIGHEST) > pos.getY() - bottom) {
				world.spawnParticle(EnumParticleTypes.SUSPENDED_DEPTH, pos.getX() + random.nextFloat(), pos.getY() + random.nextFloat(),
						pos.getZ() + random.nextFloat(), 0.0, 0.0, 0.0);
			}
		}
	}

	private static int around(final Random random) {
		return random.nextInt(REACH) - random.nextInt(REACH);
	}

	/** Not in a superflat world, all of which is near the bottom, nor where there is no sky. */
	private static boolean isIn(final World world) {
		return world.getWorldType() != WorldType.FLAT && !world.provider.getHasNoSky();
	}

	/** 1.7.10 spared players in creative mode, and had no spectators yet. */
	private static boolean seesThrough(final Entity viewer) {
		return viewer instanceof EntityPlayer && (((EntityPlayer) viewer).capabilities.isCreativeMode || ((EntityPlayer) viewer).isSpectator());
	}

	private static double addedHeight(final Entity viewer) {
		return viewer == Minecraft.getMinecraft().thePlayer ? OWN_EYES : 0.0;
	}

	private static int skyLight(final World world, final Entity viewer) {
		return world.getCombinedLight(new BlockPos(viewer.posX, viewer.posY + viewer.height * LIGHT_HEIGHT, viewer.posZ), 0) >> 20 & 15;
	}
}
