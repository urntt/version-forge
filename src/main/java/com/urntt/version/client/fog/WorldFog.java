package com.urntt.version.client.fog;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GLContext;
import org.lwjgl.opengl.NVFogDistance;

/**
 * 26.4.1's fog of the air and of lava: {@link Features#DISTANCE_FOG}, {@link Features#RAIN_FOG}, {@link Features#NETHER_FOG},
 * and {@link Features#LAVA_FOG}. That game mixes two kinds of fog, one in the air and one that hides where the world ends,
 * while OpenGL only has one; {@link TerrainFog} adds the other to the blocks. The client has one camera, so there is one of this.
 */
public final class WorldFog {
	private static final int END = 1;
	/** Where the air alone gets as thick as fog can be. */
	private static final float AIR_END = 1024.0F;
	private static final float RAIN_START = -160.0F;
	private static final float RAIN_SHORTENS = 256.0F;
	private static final float LEAST_RAIN_END = 96.0F;
	private static final float RAIN_FOG_CHANGE = 0.2F;
	/** Less than this is nothing that could be seen. */
	private static final float LEAST_RAIN_FOG = 1.0E-3F;
	private static final float DRY_BIOME = 0.5F;
	/** The light of the sky from which on, and where all of the fog of rain is seen. */
	private static final float LEAST_SKY_LIGHT = 8.0F;
	private static final float SKY_LIGHT_RANGE = 7.0F;
	private static final float THICK_START = 10.0F;
	private static final float THICK_END = 96.0F;
	/** Where the world ends: over a tenth of the way, but at least and at most so many blocks. */
	private static final float LAST_PART = 10.0F;
	private static final float LEAST_LAST_PART = 4.0F;
	private static final float MOST_LAST_PART = 64.0F;
	private static final float SKY_END = 512.0F;

	private static final float LAVA_START = 0.25F;
	private static final float LAVA_END = 1.0F;
	private static final float RESISTANT_LAVA_END = 5.0F;
	private static final float SPECTATED_LAVA_START = -8.0F;
	private static final float SPECTATED_LAVA_PART = 0.5F;

	private final TerrainFog terrain = new TerrainFog();
	private float previousRain;
	private float rain;
	private boolean isDragonNear;
	/** The fog of the air while {@link #terrain} has the one of the distance, too. */
	private float airStart;
	private float airEnd;
	private final float[] color = new float[3];

	/** After the world's tick. */
	public void tick(final Minecraft minecraft) {
		World world = minecraft.theWorld;
		Entity viewer = minecraft.getRenderViewEntity();
		if (world == null || viewer == null) {
			this.previousRain = 0.0F;
			this.rain = 0.0F;
			this.isDragonNear = false;
			return;
		}
		if (minecraft.isGamePaused()) {
			return;
		}
		this.previousRain = this.rain;
		this.rain += (rainAround(world, viewer) - this.rain) * RAIN_FOG_CHANGE;
		if (this.rain < LEAST_RAIN_FOG) {
			this.rain = 0.0F;
		}
		this.isDragonNear = world.provider.getDimensionId() == END
				&& world.loadedEntityList.stream().anyMatch(entity -> entity instanceof EntityDragon && !entity.isDead);
	}

	private static float rainAround(final World world, final Entity viewer) {
		float strength = world.getRainStrength(1.0F);
		if (strength == 0.0F) {
			return 0.0F;
		}
		Vec3 camera = ActiveRenderInfo.projectViewFromEntity(viewer, 1.0);
		BlockPos pos = new BlockPos(camera);
		float light = (world.getLightFor(EnumSkyBlock.SKY, pos) - LEAST_SKY_LIGHT) / SKY_LIGHT_RANGE;
		BiomeGenBase biome = world.getBiomeGenForCoords(pos);
		boolean isDry = !biome.canRain() && !biome.getEnableSnow();
		return strength * MathHelper.clamp_float(light, 0.0F, 1.0F) * (isDry ? DRY_BIOME : 1.0F);
	}

	/** What hides the ends of the world from the blocks, for the pictures between the fog of the air and it. */
	public TerrainFog terrain() {
		return this.terrain;
	}

	/** The game has made the color of the fog of this frame. */
	public void setColor(final float red, final float green, final float blue) {
		this.color[0] = red;
		this.color[1] = green;
		this.color[2] = blue;
	}

	/** The red, green, and blue of the fog of this frame. */
	public float[] color() {
		return this.color;
	}

	/**
	 * Sets up the fog of the air, or leaves vanilla's.
	 *
	 * @param part what is drawn next
	 * @param viewer whose eyes the picture is drawn for
	 * @param isThick whether vanilla has a thick fog here, as in the Nether and the End
	 * @param distance how far the player sees
	 * @param olderStart where vanilla's fog of the distance starts, which OptiFine lets players choose
	 * @return whether this is all of the fog, so that vanilla must not change it
	 */
	public boolean setUp(final World world, final Entity viewer, final Part part, final boolean isThick, final float distance,
			final float olderStart, final float partialTicks) {
		float voidEnd = VoidFog.end(world, viewer, distance, partialTicks);
		if (voidEnd < distance) {
			// It is always the thickest one, and starts at the same part of its way as vanilla's.
			set(part == Part.SKY ? 0.0F : olderStart * voidEnd / distance, voidEnd);
			return true;
		}
		boolean isNewer = isNewer(Features.DISTANCE_FOG);
		boolean isThickNewer = isNewer(Features.NETHER_FOG);
		float falling = isNewer(Features.RAIN_FOG) ? this.previousRain + (this.rain - this.previousRain) * partialTicks : 0.0F;
		if (isThick && !isThickNewer) {
			return false;
		}
		Air air = Air.of(isNewer, falling);
		if (isThick && world.provider.getDimensionId() != END) {
			air = new Air(THICK_START, THICK_END);
		}
		boolean isBossFog = isThickNewer && this.isDragonNear;
		if (isBossFog) {
			air = new Air(Math.min(air.start, 0.0F), THICK_END);
		}
		if (part == Part.SKY) {
			set(0.0F, isBossFog ? air.end : isNewer ? Math.min(distance, SKY_END) : distance);
			return true;
		}
		float start = isNewer ? distance - MathHelper.clamp_float(distance / LAST_PART, LEAST_LAST_PART, MOST_LAST_PART) : olderStart;
		if (air.end <= start) {
			set(air.start, air.end);
		} else if (part == Part.CLOUDS || !air.exists()) {
			// 26.4.1 draws clouds much further away, and 1.8.9's have to end in some fog.
			set(part == Part.CLOUDS ? olderStart : start, distance);
		} else if (this.terrain.use(start, distance)) {
			this.airStart = air.start;
			this.airEnd = air.end;
			set(air.start, air.end);
		} else {
			set(falling > 0.0F ? air.start : start, distance);
		}
		return true;
	}

	/** Something other than a block is drawn so far away: where the world ends, its fog is the thicker one. */
	public void startFar(final double x, final double y, final double z) {
		if (this.terrain.isUsed() && this.isFar(x, y, z)) {
			GlStateManager.setFogStart(this.terrain.start());
			GlStateManager.setFogEnd(this.terrain.end());
		}
	}

	public void endFar(final double x, final double y, final double z) {
		if (this.terrain.isUsed() && this.isFar(x, y, z)) {
			GlStateManager.setFogStart(this.airStart);
			GlStateManager.setFogEnd(this.airEnd);
		}
	}

	private boolean isFar(final double x, final double y, final double z) {
		double distance = Math.sqrt(x * x + y * y + z * z);
		return (distance - this.terrain.start()) / (this.terrain.end() - this.terrain.start()) > (distance - this.airStart) / (this.airEnd - this.airStart);
	}

	/** Whether the camera is in lava, whose fog follows 26.4.1. */
	public static boolean isInNewerLava(final Entity viewer, final float partialTicks) {
		return isNewer(Features.LAVA_FOG)
				&& ActiveRenderInfo.getBlockAtEntityViewpoint(viewer.worldObj, viewer, partialTicks).getMaterial() == Material.lava;
	}

	/** 26.4.1's fog of lava, which someone who does not burn sees through a little. */
	public static void setUpLava(final Entity viewer, final Part part, final float distance) {
		float start = LAVA_START;
		float end = LAVA_END;
		if (viewer instanceof EntityPlayer && ((EntityPlayer) viewer).isSpectator()) {
			start = SPECTATED_LAVA_START;
			end = distance * SPECTATED_LAVA_PART;
		} else if (viewer instanceof EntityLivingBase && ((EntityLivingBase) viewer).isPotionActive(Potion.fireResistance)) {
			start = 0.0F;
			end = RESISTANT_LAVA_END;
		}
		set(part == Part.SKY ? 0.0F : start, end);
	}

	private static void set(final float start, final float end) {
		GlStateManager.setFog(GL11.GL_LINEAR);
		GlStateManager.setFogStart(start);
		GlStateManager.setFogEnd(end);
		if (GLContext.getCapabilities().GL_NV_fog_distance) {
			GL11.glFogi(NVFogDistance.GL_FOG_DISTANCE_MODE_NV, NVFogDistance.GL_EYE_RADIAL_NV);
		}
	}

	private static boolean isNewer(final Feature feature) {
		return VersionRules.client(feature) == GameVersion.V26_4_1;
	}

	/** What the game sets up the fog for. */
	public enum Part {
		SKY,
		CLOUDS,
		WORLD
	}

	/** The fog between the camera and what it sees: from where to where it gets as thick as it can. */
	private static final class Air {
		private static final Air CLEAR = new Air(Float.MAX_VALUE, Float.MAX_VALUE);

		private final float start;
		private final float end;

		private Air(final float start, final float end) {
			this.start = start;
			this.end = end;
		}

		/** @param rain how much of the fog of rain there is, from 0 to 1 */
		private static Air of(final boolean isNewer, final float rain) {
			float start = RAIN_START * rain;
			float end = Math.max(LEAST_RAIN_END, AIR_END - RAIN_SHORTENS * rain);
			if (isNewer) {
				return new Air(start, end);
			}
			// 1.8.9's air is clear, so its fog has to come with the rain: a part of the fog there is during all of it.
			return rain == 0.0F ? CLEAR : new Air(start, start + (end - start) / rain);
		}

		private boolean exists() {
			return this != CLEAR;
		}
	}
}
