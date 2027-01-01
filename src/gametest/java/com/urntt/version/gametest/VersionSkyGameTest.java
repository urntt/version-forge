package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.init.Blocks;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.client.IRenderHandler;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.Project;

/** Checks the colors that light has, how high the clouds are, and the sky below the horizon, with both versions of each. */
final class VersionSkyGameTest implements ClientGameTest {
	/** Made from 26.4.1's keyframes and shader by a separate program: a situation in each line, and the 256 colors in it. */
	private static final String LIGHTMAPS = "/version-gametest/lightmap.txt";
	private static final Method UPDATE_LIGHTMAP = Internals.method(EntityRenderer.class, "updateLightmap", float.class);
	private static final int LIGHTS = 256;
	private static final int COLOR_DIGITS = 6;
	private static final int COLORS = 3;
	private static final int BYTE = 0xFF;
	/** Of 255: the newer game keeps some of its numbers with less precision. */
	private static final int LIGHTMAP_PRECISION = 1;
	private static final int NOON = 6000;

	private static final double HIGH = 150.0;
	private static final float CLOUDS_ABOVE = 0.33F;

	private static final float FIELD_OF_VIEW = 10.0F;
	private static final float NEAR = 0.05F;
	private static final float VIEW_DISTANCE = 128.0F;
	/** Of 255: the cover gets thicker in steps. */
	/** What a picture of the sky is before anything is drawn. */
	private static final int[] CLEARED = {255, 0, 255};
	private static final double SKY_PRECISION = 5.0;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		new Course(context).hover(0.5, Course.GROUND + 3.0, 0.5, 0.0F);
		context.runOnClient(VersionSkyGameTest::checkLightmap);
		context.runOnClient(VersionSkyGameTest::checkCloudHeight);
		context.runOnClient(VersionSkyGameTest::checkCloudOrder);
		context.runOnClient(VersionSkyGameTest::checkSkyBelow);
		Settings.choose(context, Features.SKY_BELOW, GameVersion.V26_4_1);
		Settings.choose(context, Features.LIGHTMAP, GameVersion.V26_4_1);
		context.takeScreenshot("version-sky");
		Settings.choose(context, Features.SKY_BELOW, GameVersion.VANILLA);
		Settings.choose(context, Features.LIGHTMAP, GameVersion.VANILLA);
		context.leaveWorld();
	}

	// Lightmap

	private static void checkLightmap(final Minecraft client) {
		World world = client.theWorld;
		WorldProvider real = world.provider;
		float gamma = client.gameSettings.gammaSetting;
		int differing = 0;
		try (BufferedReader lines = new BufferedReader(new InputStreamReader(VersionSkyGameTest.class.getResourceAsStream(LIGHTMAPS),
				StandardCharsets.UTF_8))) {
			for (String line : (Iterable<String>) lines.lines()::iterator) {
				String[] parts = line.split(" ");
				prepare(client, parts);
				Settings.chooseNow(Features.LIGHTMAP, GameVersion.VANILLA);
				int[] older = lightmap(client);
				Settings.chooseNow(Features.LIGHTMAP, GameVersion.V26_4_1);
				int[] newer = lightmap(client);
				differing += Arrays.equals(older, newer) ? 0 : 1;
				int worst = 0;
				for (int i = 0; i < LIGHTS; i++) {
					int expected = Integer.parseInt(parts[parts.length - 1].substring(i * COLOR_DIGITS, (i + 1) * COLOR_DIGITS), 16);
					int off = difference(expected, newer[i]);
					worst = Math.max(worst, off);
					check(off <= LIGHTMAP_PRECISION, String.format("%s, the light %d from blocks and %d from the sky should be %06x, was %06x", parts[0], i % 16,
							i / 16, expected, newer[i] & 0xFFFFFF));
				}
				LOGGER.info("The colors of the light in the situation {} differ by {} of 255 at most; no light is {}, was {} in 1.8.9", parts[0], worst,
						Integer.toHexString(newer[0]), Integer.toHexString(older[0]));
				Scenery.setProvider(world, real);
				client.thePlayer.removePotionEffect(Potion.nightVision.id);
			}
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		check(differing >= 20, "26.4.1's light should differ in all situations, but does in " + differing);
		checkUpload(client);
		Settings.chooseNow(Features.LIGHTMAP, GameVersion.VANILLA);
		client.gameSettings.gammaSetting = gamma;
		world.setWorldTime(NOON);
		world.setRainStrength(0.0F);
		world.setThunderStrength(0.0F);
		Scenery.setBoss(client, 0.0F);
	}

	/** The name of the situation, its time, rain, thunder, whether there is lightning, ticks of Night Vision, how near a boss is, brightness, flicker, dimension. */
	private static void prepare(final Minecraft client, final String[] parts) {
		World world = client.theWorld;
		world.setWorldTime(Integer.parseInt(parts[1]));
		world.setRainStrength(Float.parseFloat(parts[2]));
		world.setThunderStrength(Float.parseFloat(parts[3]));
		world.setLastLightningBolt(2 * Integer.parseInt(parts[4]));
		int nightVision = Integer.parseInt(parts[5]);
		if (nightVision > 0) {
			client.thePlayer.addPotionEffect(new PotionEffect(Potion.nightVision.id, nightVision));
		}
		Scenery.setBoss(client, Float.parseFloat(parts[6]));
		client.gameSettings.gammaSetting = Float.parseFloat(parts[7]);
		Internals.set(client.entityRenderer, EntityRenderer.class, "torchFlickerX", Float.parseFloat(parts[8]) * 10.0F);
		int dimension = Integer.parseInt(parts[9]);
		if (dimension != 0) {
			Scenery.enter(world, dimension);
		}
	}

	private static int[] lightmap(final Minecraft client) {
		Internals.set(client.entityRenderer, EntityRenderer.class, "lightmapUpdateNeeded", true);
		Internals.call(UPDATE_LIGHTMAP, client.entityRenderer, 0.0F);
		return ((int[]) Internals.get(client.entityRenderer, EntityRenderer.class, "lightmapColors")).clone();
	}

	private static int difference(final int first, final int second) {
		int most = 0;
		for (int shift = 0; shift < COLORS * 8; shift += 8) {
			most = Math.max(most, Math.abs((first >> shift & BYTE) - (second >> shift & BYTE)));
		}
		return most;
	}

	/** What OpenGL has is what was worked out. */
	private static void checkUpload(final Minecraft client) {
		int[] colors = lightmap(client);
		GlStateManager.bindTexture(((DynamicTexture) Internals.get(client.entityRenderer, EntityRenderer.class,
				"lightmapTexture")).getGlTextureId());
		ByteBuffer pixels = BufferUtils.createByteBuffer(LIGHTS * 4);
		GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
		for (int i = 0; i < LIGHTS; i++) {
			int found = (pixels.get(i * 4) & BYTE) << 16 | (pixels.get(i * 4 + 1) & BYTE) << 8 | pixels.get(i * 4 + 2) & BYTE;
			check(found == (colors[i] & 0xFFFFFF), "OpenGL should have the color " + Integer.toHexString(colors[i]) + ", but has " + Integer.toHexString(found));
		}
	}

	// Clouds

	private static void checkCloudHeight(final Minecraft client) {
		int clouds = client.gameSettings.clouds;
		int chunks = client.gameSettings.renderDistanceChunks;
		client.gameSettings.renderDistanceChunks = 8;
		for (GameVersion version : Features.CLOUD_HEIGHT.versions()) {
			Settings.chooseNow(Features.CLOUD_HEIGHT, version);
			for (int kind : new int[] {1, 2}) {
				client.gameSettings.clouds = kind;
				List<DrawnVertices.Vertex> drawn = DrawnVertices.of(() -> client.renderGlobal.renderClouds(1.0F, 2));
				double lowest = drawn.stream().mapToDouble(vertex -> vertex.y).min().orElse(Double.NaN) + client.thePlayer.posY - CLOUDS_ABOVE;
				double highest = drawn.stream().mapToDouble(vertex -> vertex.y).max().orElse(Double.NaN) + client.thePlayer.posY - CLOUDS_ABOVE;
				LOGGER.info("In {}, the clouds are from {} to {} with setting {}", version.id(), lowest, highest, kind);
				double expected = version == GameVersion.V26_4_1 ? 192.0 : 128.0;
				check(Math.abs(lowest - expected) < 0.01 && Math.abs(highest - expected - (kind == 2 ? 4.0 : 0.0)) < 0.01, "the clouds should be at "
						+ expected + " in " + version.id() + ", but are from " + lowest + " to " + highest);
			}
		}
		Settings.chooseNow(Features.CLOUD_HEIGHT, GameVersion.VANILLA);
		client.gameSettings.clouds = clouds;
		client.gameSettings.renderDistanceChunks = chunks;
	}

	/** Clouds above the player are drawn before the world, and those below after it. */
	private static void checkCloudOrder(final Minecraft client) {
		int clouds = client.gameSettings.clouds;
		int chunks = client.gameSettings.renderDistanceChunks;
		client.gameSettings.clouds = 2;
		client.gameSettings.renderDistanceChunks = 8;
		EntityPlayerSP player = client.thePlayer;
		double height = player.posY;
		StringBuilder order = new StringBuilder();
		client.theWorld.provider.setCloudRenderer(new IRenderHandler() {
			@Override
			public void render(final float partialTicks, final WorldClient world, final Minecraft minecraft) {
				// The game counts the entities while it draws the world.
				int counted = (int) Internals.get(client.renderGlobal, RenderGlobal.class, "countEntitiesTotal");
				order.append(counted < 0 ? "before " : "after ");
			}
		});
		for (double at : new double[] {height, HIGH, HIGH * 2.0}) {
			player.setPosition(player.posX, at, player.posZ);
			player.lastTickPosY = at;
			player.prevPosY = at;
			for (GameVersion version : Features.CLOUD_HEIGHT.versions()) {
				Settings.chooseNow(Features.CLOUD_HEIGHT, version);
				Internals.set(client.renderGlobal, RenderGlobal.class, "countEntitiesTotal", -1);
				Internals.set(client.renderGlobal, RenderGlobal.class, "renderEntitiesStartupCounter", 0);
				client.getFramebuffer().bindFramebuffer(true);
				client.entityRenderer.renderWorld(1.0F, System.nanoTime());
			}
		}
		player.setPosition(player.posX, height, player.posZ);
		client.theWorld.provider.setCloudRenderer(null);
		Settings.chooseNow(Features.CLOUD_HEIGHT, GameVersion.VANILLA);
		client.gameSettings.clouds = clouds;
		client.gameSettings.renderDistanceChunks = chunks;
		check(order.toString().equals("before before after before after after "), "on the ground, at 150, and at 300 blocks, the clouds are drawn " + order);
	}

	// The sky below

	private static void checkSkyBelow(final Minecraft client) {
		EntityPlayerSP player = client.thePlayer;
		double height = player.posY;
		checkSky(client, "in the air", -1.0, -8.0);
		BlockPos eyes = new BlockPos(player.getPositionEyes(1.0F));
		IBlockState before = client.theWorld.getBlockState(eyes);
		client.theWorld.setBlockState(eyes, Blocks.water.getDefaultState());
		checkSky(client, "in water", 40.0, 20.0);
		client.theWorld.setBlockState(eyes, before);
		for (double at : new double[] {-1.7, -1.5, -20.0}) {
			player.setPosition(player.posX, at, player.posZ);
			player.prevPosY = at;
			player.lastTickPosY = at;
			// The eyes are 1.62 above the feet.
			checkSky(client, "at a height of " + at, at == -1.5 ? -1.0 : 15.0, at == -1.5 ? -8.0 : 10.0);
		}
		player.setPosition(player.posX, height, player.posZ);
		Settings.chooseNow(Features.SKY_BELOW, GameVersion.VANILLA);
	}

	/** Compares the sky at many angles with vanilla's, over which the color of the fog lies from one angle on, and hides it from another. */
	private static void checkSky(final Minecraft client, final String where, final double start, final double end) {
		float[] fog = Fog.color(client, 1.0F);
		int angles = 0;
		int mixed = 0;
		double worst = 0.0;
		StringBuilder seen = new StringBuilder();
		for (double angle = -60.0; angle <= 45.0; angle += angle > -10.0 && angle < 0.0 || angle > start - 25.0 && angle < start ? 1.0 : 5.0) {
			Settings.chooseNow(Features.SKY_BELOW, GameVersion.VANILLA);
			int[] older = sky(client, (float) angle);
			Settings.chooseNow(Features.SKY_BELOW, GameVersion.V26_4_1);
			int[] newer = sky(client, (float) angle);
			// 26.4.1 draws nothing below the horizon before it lays the color over it, where vanilla has its lower plane.
			int[] below = angle < 0.0 ? CLEARED : older;
			double part = Math.max(0.0, Math.min((angle - start) / (end - start), 1.0));
			double cover = part * part * (3.0 - 2.0 * part);
			angles++;
			mixed += cover > 0.05 && cover < 0.95 ? 1 : 0;
			for (int color = 0; color < COLORS; color++) {
				double expected = below[color] * (1.0 - cover) + fog[color] * BYTE * cover;
				worst = Math.max(worst, Math.abs(expected - newer[color]));
				check(Math.abs(expected - newer[color]) <= SKY_PRECISION, "the sky " + where + " at " + angle + " degrees should be " + expected + " with "
						+ cover + " of the fog's color " + Arrays.toString(fog) + " over " + Arrays.toString(below) + ", was " + Arrays.toString(newer));
			}
			if (Math.abs(angle % 10.0) < 1.0E-6) {
				seen.append(' ').append((int) angle).append(": ").append(Arrays.toString(newer));
			}
		}
		LOGGER.info("The sky {} is off by {} of 255 at most at {} angles, and is{}", where, worst, angles, seen);
		check(angles >= 20 && mixed >= 3, "there should be enough angles, but were " + angles + ", " + mixed + " of them where the color gets thicker");
	}

	/** The color of the sky, drawn over {@link #CLEARED}, in the middle of a picture in the direction of {@code angle} above the horizon. */
	private static int[] sky(final Minecraft client, final float angle) {
		client.getFramebuffer().bindFramebuffer(true);
		GlStateManager.viewport(0, 0, client.displayWidth, client.displayHeight);
		Fog.of(client, Fog.SKY, VIEW_DISTANCE);
		GlStateManager.clearColor(1.0F, 0.0F, 1.0F, 1.0F);
		GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
		GlStateManager.matrixMode(GL11.GL_PROJECTION);
		GlStateManager.pushMatrix();
		GlStateManager.loadIdentity();
		Project.gluPerspective(FIELD_OF_VIEW, (float) client.displayWidth / client.displayHeight, NEAR, VIEW_DISTANCE * 2.0F);
		GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		GlStateManager.pushMatrix();
		GlStateManager.loadIdentity();
		GlStateManager.rotate(-angle, 1.0F, 0.0F, 0.0F);
		GlStateManager.enableCull();
		GlStateManager.enableDepth();
		client.renderGlobal.renderSky(1.0F, 2);
		ByteBuffer pixel = BufferUtils.createByteBuffer(4);
		GL11.glReadPixels(client.displayWidth / 2, client.displayHeight / 2, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
		GlStateManager.popMatrix();
		GlStateManager.matrixMode(GL11.GL_PROJECTION);
		GlStateManager.popMatrix();
		GlStateManager.matrixMode(GL11.GL_MODELVIEW);
		GlStateManager.disableFog();
		return new int[] {pixel.get(0) & BYTE, pixel.get(1) & BYTE, pixel.get(2) & BYTE};
	}
}
