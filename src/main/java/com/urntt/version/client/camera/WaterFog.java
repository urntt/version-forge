package com.urntt.version.client.camera;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.PosedPlayer;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.entity.Entity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.BiomeGenSwamp;

/**
 * {@link Features#WATER_FOG}: 26.4.1's fog of water. The player's eyes get used to the water, which moves the fog away and
 * makes it brighter, and forget it again ten times as fast above the water. Swamps have a fog of their own, which mixes with
 * the other one near their borders. The client has one camera, so there is one of this.
 */
public final class WaterFog {
	/** Where the fog starts, so there is some of it everywhere. */
	private static final float START = -8.0F;
	private static final float END = 96.0F;
	/** The part of the way to {@link #END} that is left in a swamp. */
	private static final float SWAMP_END = 0.85F;
	/** The part of the way that the player sees from the start. */
	private static final float LEAST_VISION = 0.25F;
	private static final float[] COLOR = {5.0F / 255.0F, 5.0F / 255.0F, 51.0F / 255.0F};
	private static final float[] SWAMP_COLOR = {35.0F / 255.0F, 35.0F / 255.0F, 23.0F / 255.0F};

	/** After the first of these times the player has the most part of the vision, after the second all of it. */
	private static final int MOST_VISION_TICKS = 100;
	private static final int VISION_TICKS = 600;
	private static final float MOST_VISION = 0.6F;
	private static final int FORGOTTEN_PER_TICK = 10;
	private static final int SPECTATED_PER_TICK = 10;

	/** Biomes are mixed from cells of this many blocks, with these weights along each axis. */
	private static final int CELL = 4;
	private static final double[] WEIGHTS = {0.0, 1.0, 4.0, 6.0, 4.0, 1.0, 0.0};
	private static final double WEIGHTS_SUM = 16.0;
	private static final int CELLS_BEFORE = 2;

	private EntityPlayerSP player;
	private int visionTime;
	/** How much of the biomes around the camera is swamp, from 0 to 1. */
	private float previousSwamp;
	private float swamp;

	/** After the world's tick. */
	public void tick(final Minecraft minecraft) {
		if (minecraft.theWorld == null || minecraft.thePlayer == null) {
			// Keeping the player would keep the whole world they were in.
			this.player = null;
			return;
		}
		if (minecraft.isGamePaused()) {
			return;
		}
		boolean isNew = this.player != minecraft.thePlayer;
		if (isNew) {
			this.player = minecraft.thePlayer;
			this.visionTime = 0;
		}
		int change = -FORGOTTEN_PER_TICK;
		if (this.areEyesInWater()) {
			change = this.player.isSpectator() ? SPECTATED_PER_TICK : 1;
		}
		this.visionTime = Math.max(0, Math.min(this.visionTime + change, VISION_TICKS));

		Entity viewer = minecraft.getRenderViewEntity();
		this.previousSwamp = this.swamp;
		this.swamp = viewer == null ? 0.0F : swampAround(minecraft.theWorld, ActiveRenderInfo.projectViewFromEntity(viewer, 1.0));
		if (isNew) {
			this.previousSwamp = this.swamp;
		}
	}

	private boolean areEyesInWater() {
		return ((PosedPlayer) this.player).version$areEyesInWater();
	}

	private static float swampAround(final World world, final Vec3 camera) {
		double x = camera.xCoord / CELL - 0.5;
		double z = camera.zCoord / CELL - 0.5;
		int cellX = MathHelper.floor_double(x);
		int cellZ = MathHelper.floor_double(z);
		double found = 0.0;
		for (int i = 0; i < WEIGHTS.length - 1; i++) {
			for (int j = 0; j < WEIGHTS.length - 1; j++) {
				BlockPos pos = new BlockPos((cellX - CELLS_BEFORE + i) * CELL + CELL / 2, 0, (cellZ - CELLS_BEFORE + j) * CELL + CELL / 2);
				if (world.isBlockLoaded(pos) && isSwamp(world.getBiomeGenForCoords(pos))) {
					found += weight(i, x - cellX) * weight(j, z - cellZ);
				}
			}
		}
		return (float) (found / (WEIGHTS_SUM * WEIGHTS_SUM));
	}

	/** The weight of a cell for a camera that is {@code within} of the way through its own. */
	private static double weight(final int cell, final double within) {
		return WEIGHTS[cell + 1] + (WEIGHTS[cell] - WEIGHTS[cell + 1]) * within;
	}

	/** Also a changed swamp and one that another mod adds. */
	private static boolean isSwamp(final BiomeGenBase biome) {
		return BiomeGenSwamp.class.isAssignableFrom(biome.getBiomeClass());
	}

	/** The version that the fog of the water around the camera follows, or vanilla if it is not in water. */
	public static GameVersion around(final Entity viewer, final float partialTicks) {
		GameVersion version = VersionRules.client(Features.WATER_FOG);
		return version != GameVersion.VANILLA && ActiveRenderInfo.getBlockAtEntityViewpoint(viewer.worldObj, viewer, partialTicks).getMaterial()
				== Material.water ? version : GameVersion.VANILLA;
	}

	/** The red, green, and blue of the fog before the eyes get used to it. */
	public float[] color(final float partialTicks) {
		float inSwamp = this.swamp(partialTicks);
		float[] color = new float[COLOR.length];
		for (int i = 0; i < color.length; i++) {
			color[i] = COLOR[i] + (SWAMP_COLOR[i] - COLOR[i]) * inSwamp;
		}
		return color;
	}

	/** How bright eyes that got used to the water see a fog of this color: up to as bright as the color can be. */
	public float brightness(final Entity viewer, final float red, final float green, final float blue) {
		float brightest = Math.max(red, Math.max(green, blue));
		return red == 0.0F || green == 0.0F || blue == 0.0F ? 1.0F : 1.0F + this.vision(viewer) * (1.0F / brightest - 1.0F);
	}

	/** From where to where the fog gets as thick as it can. */
	public float start() {
		return START;
	}

	public float end(final Entity viewer, final float partialTicks) {
		float end = END * (1.0F + (SWAMP_END - 1.0F) * this.swamp(partialTicks));
		return end * Math.max(LEAST_VISION, this.vision(viewer));
	}

	private float swamp(final float partialTicks) {
		return this.previousSwamp + (this.swamp - this.previousSwamp) * partialTicks;
	}

	/** How much the eyes that the camera looks through are used to water, from 0 to 1. */
	private float vision(final Entity viewer) {
		if (viewer != this.player) {
			return viewer instanceof EntityPlayerSP ? 0.0F : 1.0F;
		}
		if (!this.areEyesInWater()) {
			return 0.0F;
		}
		float first = Math.min(1.0F, (float) this.visionTime / MOST_VISION_TICKS);
		float then = Math.max(0.0F, (float) (this.visionTime - MOST_VISION_TICKS) / (VISION_TICKS - MOST_VISION_TICKS));
		return first * MOST_VISION + then * (1.0F - MOST_VISION);
	}
}
