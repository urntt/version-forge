package com.urntt.version.client.light;

import com.urntt.version.feature.Features;
import net.minecraft.world.World;

/**
 * {@link Features#LIGHTMAP}: the colors that 26.4.1 gives every pair of light from blocks and from the sky ({@code Lightmap}
 * and its shader). Light from blocks is warm where it is weak, the sky gets darker and bluer at night, and some light is
 * everywhere, which depends on the dimension.
 */
public final class NewerLightmap {
	private static final int LEVELS = 16;
	private static final int NETHER = -1;
	private static final int END = 1;

	private static final float[] OVERWORLD_LIGHT = rgb(0x0A0A0A);
	private static final float[] NETHER_LIGHT = rgb(0x302821);
	private static final float[] END_LIGHT = rgb(0x3F473F);
	private static final float[] NIGHT_VISION = rgb(0x999999);
	private static final float[] BLOCK_LIGHT = rgb(0xFFD88C);
	/** How much weaker the red and the green of the sky's light are at night. */
	private static final float NIGHT_COLOR = 122.0F / 255.0F;
	private static final float NIGHT_STRENGTH = 0.24F;
	private static final float BLOCK_STRENGTH = 1.4F;
	private static final float MOST_WHITE = 0.9F;
	/** How much of a night rain and thunder make. */
	private static final float RAIN = 0.3125F;
	private static final float THUNDER = 0.52734375F;
	/** What bosses leave of each color. */
	private static final float[] DARKENED = {0.7F, 0.6F, 0.6F};

	private static final int DAY = 24000;
	/** When the night starts to fall and to end, and how long both take. */
	private static final int DUSK = 11270;
	private static final int DAWN = 22860;
	private static final float TWILIGHT = 1870.0F;

	private final float[] ambient;
	private final float[] sky = new float[3];
	private final float flicker;
	private final float darkening;
	private final float gamma;

	/**
	 * @param flicker how much brighter than usual the light of blocks is right now
	 * @param nightVision how much of Night Vision there is, from 0 to 1
	 * @param darkening how much a boss darkens the world, from 0 to 1
	 * @param gamma the player's brightness, from 0 to 1
	 */
	public NewerLightmap(final World world, final float flicker, final float nightVision, final float darkening, final float gamma) {
		int dimension = world.provider.getDimensionId();
		float[] light = dimension == NETHER ? NETHER_LIGHT : dimension == END ? END_LIGHT : OVERWORLD_LIGHT;
		this.ambient = new float[light.length];
		for (int i = 0; i < light.length; i++) {
			this.ambient[i] = Math.max(light[i], NIGHT_VISION[i] * nightVision);
		}
		if (!world.provider.getHasNoSky()) {
			float night = nightOf(world);
			float strength = world.getLastLightningBolt() > 0 ? 1.0F : 1.0F - (1.0F - NIGHT_STRENGTH) * night;
			float color = 1.0F - (1.0F - NIGHT_COLOR) * night;
			this.sky[0] = color * strength;
			this.sky[1] = color * strength;
			this.sky[2] = strength;
		}
		this.flicker = flicker;
		this.darkening = darkening;
		this.gamma = gamma;
	}

	/** How much of the night's light the sky has, from 0 to 1. */
	private static float nightOf(final World world) {
		float time = Math.floorMod(world.getWorldTime(), DAY);
		float night;
		if (time >= DAWN || time < DAY - DAWN) {
			night = 1.0F - ((time + DAY - DAWN) % DAY) / TWILIGHT;
		} else {
			night = (time - DUSK) / TWILIGHT;
		}
		night = Math.max(0.0F, Math.min(night, 1.0F));
		float thunder = world.getThunderStrength(1.0F);
		night += (1.0F - night) * RAIN * (world.getRainStrength(1.0F) - thunder);
		return night + (1.0F - night) * THUNDER * thunder;
	}

	/** Fills in the colors in the order of the game's texture: rows of the light of blocks, one for each light of the sky. */
	public void fill(final int[] colors) {
		for (int skyLight = 0; skyLight < LEVELS; skyLight++) {
			for (int blockLight = 0; blockLight < LEVELS; blockLight++) {
				colors[skyLight * LEVELS + blockLight] = this.color(skyLight, blockLight);
			}
		}
	}

	private int color(final int skyLight, final int blockLight) {
		float fromSky = brightness(skyLight);
		float fromBlocks = brightness(blockLight) * (BLOCK_STRENGTH + this.flicker);
		float level = 2.0F * blockLight / (LEVELS - 1) - 1.0F;
		float white = MOST_WHITE * level * level;
		float[] color = new float[3];
		float brightest = 0.0F;
		for (int i = 0; i < color.length; i++) {
			float light = this.ambient[i] + this.sky[i] * fromSky + (BLOCK_LIGHT[i] + (1.0F - BLOCK_LIGHT[i]) * white) * fromBlocks;
			color[i] = limit(light * (1.0F - (1.0F - DARKENED[i]) * this.darkening));
			brightest = Math.max(brightest, color[i]);
		}
		float left = 1.0F - brightest;
		// The brightest color is brightened, and the others keep their share of it.
		float brightened = 1.0F + this.gamma * ((1.0F - left * left * left * left) / brightest - 1.0F);
		int packed = 0xFF;
		for (float part : color) {
			packed = packed << 8 | Math.round(limit(part * brightened) * 255.0F);
		}
		return packed;
	}

	private static float brightness(final int light) {
		float level = (float) light / (LEVELS - 1);
		return level / (4.0F - 3.0F * level);
	}

	private static float limit(final float value) {
		return Math.max(0.0F, Math.min(value, 1.0F));
	}

	private static float[] rgb(final int color) {
		return new float[] {(color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F};
	}
}
