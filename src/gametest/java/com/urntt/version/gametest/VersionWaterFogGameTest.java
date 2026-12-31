package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.PosedPlayer;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.util.Arrays;
import java.util.function.IntPredicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.client.IRenderHandler;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GLContext;
import org.lwjgl.opengl.NVFogDistance;

/** Reads the fog that the game sets up under water: while the eyes get used to it, in swamps, and with what else changes it. */
final class VersionWaterFogGameTest implements ClientGameTest {
	private static final Method SETUP_FOG = Internals.method(EntityRenderer.class, "setupFog", int.class, float.class);
	private static final Method UPDATE_FOG_COLOR = Internals.method(EntityRenderer.class, "updateFogColor", float.class);
	private static final Method RENDER_CLOUDS = Internals.method(EntityRenderer.class, "renderCloudsCheck", RenderGlobal.class, float.class, int.class);
	private static final double X = 0.5;
	private static final double Y = Course.GROUND + 1.0;
	private static final double Z = 0.5;
	private static final BlockPos LOW = new BlockPos(-3, Course.GROUND, -3);
	private static final BlockPos HIGH = new BlockPos(3, Course.GROUND + 4, 3);
	/** Out of the water, and near enough for the server to take the way there. */
	private static final double ABOVE = 8.0;
	private static final int SKY = -1;
	private static final int WORLD = 0;
	private static final float VIEW_DISTANCE = 128.0F;
	/** How bright the game takes the light around the player for, which 1.8.9 darkens the fog with. */
	private static final float LIGHT = 0.5F;
	private static final double PRECISION = 1.0E-3;
	private static final int SWAMP = BiomeGenBase.swampland.biomeID;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		course.hover(X, Y, Z, 0.0F);
		checkAir(context);
		Settings.choose(context, Features.WATER_FOG, GameVersion.V26_4_1);
		checkVision(context, course);
		checkForgetting(context);
		context.runOnClient(VersionWaterFogGameTest::checkWithEffects);
		context.runOnClient(VersionWaterFogGameTest::checkOrder);
		context.runOnClient(VersionWaterFogGameTest::checkClouds);
		checkSwamp(context);
		checkFrames(context);
		Settings.choose(context, Features.WATER_FOG, GameVersion.VANILLA);
		context.leaveWorld();
	}

	/** Out of the water nothing differs. */
	private static void checkAir(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			String[] found = new String[2];
			for (int i = 0; i < found.length; i++) {
				Settings.chooseNow(Features.WATER_FOG, i == 0 ? GameVersion.VANILLA : GameVersion.V26_4_1);
				found[i] = describe(client, WORLD) + ", " + Arrays.toString(color(client));
			}
			check(found[0].equals(found[1]) && found[0].startsWith("from 96.0 to 128.0"), "the fog of the air should stay " + found[0] + ", was " + found[1]);
		});
	}

	/** The eyes start to get used to the water in the first tick in it. */
	private static void checkVision(final ClientGameTestContext context, final Course course) {
		course.fill(LOW, HIGH, Blocks.water.getDefaultState());
		int before = context.computeOnClient(client -> client.thePlayer.ticksExisted) - ticksUnderWater(context);
		StringBuilder ends = new StringBuilder();
		for (int ticks = 0; ticks < 125; ticks = context.computeOnClient(client -> client.thePlayer.ticksExisted) - before) {
			context.waitTick();
			int now = context.computeOnClient(client -> client.thePlayer.ticksExisted) - before;
			double vision = now <= 100 ? now / 100.0 * 0.6 : 0.6 + (now - 100) / 500.0 * 0.4;
			float[] fog = context.computeOnClient(client -> fog(client, WORLD));
			if (now % 25 == 0) {
				ends.append(' ').append(now).append(": ").append(fog[1]);
			}
			check(Math.abs(fog[0] + 8.0) < PRECISION && Math.abs(fog[1] - 96.0 * Math.max(0.25, vision)) < PRECISION, "after " + now
					+ " ticks under water the fog should end after " + 96.0 * Math.max(0.25, vision) + " blocks, but goes " + describe(fog));
			if (now == 100) {
				context.runOnClient(client -> {
					expectColor("after 100 ticks under water", color(client), 17.0 / 255.0, 17.0 / 255.0, 173.4 / 255.0);
					client.thePlayer.addPotionEffect(new PotionEffect(Potion.nightVision.id, 1000));
					expectColor("after 100 ticks under water with night vision", color(client), 17.0 / 255.0, 17.0 / 255.0, 173.4 / 255.0);
					client.thePlayer.removePotionEffect(Potion.nightVision.id);
				});
			}
		}
		LOGGER.info("The fog under water ends after these blocks:{}", ends);

		context.runOnServer(server -> GameRuleValues.player(server).setGameType(WorldSettings.GameType.SPECTATOR));
		context.waitFor("the player to be a spectator", client -> client.thePlayer.isSpectator());
		context.waitTicks(49);
		context.runOnClient(client -> {
			expectFog("once a spectator is used to the water", fog(client, WORLD), -8.0, 96.0);
			expectFog("in the sky", fog(client, SKY), 0.0, 96.0);
			expectColor("once a spectator is used to the water", color(client), 5.0 / 51.0, 5.0 / 51.0, 1.0);
			if (GLContext.getCapabilities().GL_NV_fog_distance) {
				GL11.glFogi(NVFogDistance.GL_FOG_DISTANCE_MODE_NV, NVFogDistance.GL_EYE_PLANE_ABSOLUTE_NV);
				fog(client, WORLD);
				check(GL11.glGetInteger(NVFogDistance.GL_FOG_DISTANCE_MODE_NV) == NVFogDistance.GL_EYE_RADIAL_NV, "the fog should be as far on all sides");
			}
			Internals.set(client.entityRenderer, EntityRenderer.class, "farPlaneDistance", 48.0F);
			Internals.call(SETUP_FOG, client.entityRenderer, WORLD, 1.0F);
			expectFog("where the world ends earlier", readFog(), -8.0, 48.0);
		});
	}

	/** For how many ticks the player's eyes have been in the water that has just appeared, which are few. */
	private static int ticksUnderWater(final ClientGameTestContext context) {
		float blue = context.computeOnClient(client -> {
			check(((PosedPlayer) client.thePlayer).version$areEyesInWater(), "the player's eyes should be in the water");
			// Its first 42 ticks look the same, so the color tells.
			return color(client)[2];
		});
		int ticks = Math.round((blue * 255.0F / 51.0F - 1.0F) / 4.0F / 0.6F * 100.0F);
		check(ticks > 0 && ticks < 10, "the player should have been under water for a few ticks, but the blue " + blue + " tells of " + ticks);
		return ticks;
	}

	private static void checkForgetting(final ClientGameTestContext context) {
		context.runOnClient(client -> client.thePlayer.setPosition(X, Y + ABOVE, Z));
		context.waitTicks(20);
		context.runOnClient(client -> client.thePlayer.setPosition(X, Y, Z));
		context.waitTick();
		context.runOnClient(client -> expectFog("a tick after 20 ticks out of the water", fog(client, WORLD), -8.0, 96.0 * (0.6 + 0.4 * 310.0 / 500.0)));
		context.waitTicks(30);
	}

	private static void checkWithEffects(final Minecraft client) {
		EntityPlayerSP player = client.thePlayer;
		ItemStack helmet = new ItemStack(Items.diamond_helmet);
		helmet.addEnchantment(Enchantment.respiration, 3);
		for (GameVersion version : Features.WATER_FOG.versions()) {
			Settings.chooseNow(Features.WATER_FOG, version);
			boolean newer = version == GameVersion.V26_4_1;
			String[] fogs = new String[3];
			float[][] colors = new float[3][];
			for (int i = 0; i < fogs.length; i++) {
				player.inventory.armorInventory[3] = i == 1 ? helmet : null;
				if (i == 2) {
					player.addPotionEffect(new PotionEffect(Potion.waterBreathing.id, 1000));
				}
				fogs[i] = describe(client, WORLD);
				colors[i] = color(client);
			}
			player.removePotionEffect(Potion.waterBreathing.id);
			String expected = newer ? "[from -8.0 to 96.0, from -8.0 to 96.0, from -8.0 to 96.0]"
					: version == GameVersion.V1_7_10 ? "[0.10 thick, 0.01 thick, 0.05 thick]" : "[0.10 thick, 0.01 thick, 0.01 thick]";
			LOGGER.info("Under water with nothing, Respiration III, and Water Breathing in {}, the fog is {}, and its color {}", version.id(),
					Arrays.toString(fogs), Arrays.deepToString(colors));
			check(Arrays.toString(fogs).equals(expected), "the fog should be " + expected + ", was " + Arrays.toString(fogs));
			if (newer) {
				for (float[] color : colors) {
					expectColor("in 26.4.1", color, 5.0 / 51.0, 5.0 / 51.0, 1.0);
				}
			} else {
				expectColor("in " + version.id(), colors[0], 0.02 * LIGHT, 0.02 * LIGHT, 0.2 * LIGHT);
				expectColor("with Respiration III in " + version.id(), colors[1], 0.62 * LIGHT, 0.62 * LIGHT, 0.8 * LIGHT);
				double added = version == GameVersion.V1_7_10 ? 0.0 : 0.6;
				expectColor("with Water Breathing in " + version.id(), colors[2], (0.02 + added) * LIGHT, (0.02 + added) * LIGHT, (0.2 + added) * LIGHT);
			}
		}
	}

	/** Blindness and the fog of another mod come before that of the water. */
	private static void checkOrder(final Minecraft client) {
		client.thePlayer.addPotionEffect(new PotionEffect(Potion.blindness.id, 1000));
		expectFog("of a blind player", fog(client, WORLD), 1.25, 5.0);
		expectColor("of a blind player", color(client), 0.0, 0.0, 0.0);
		client.thePlayer.removePotionEffect(Potion.blindness.id);
		OtherFog other = new OtherFog();
		MinecraftForge.EVENT_BUS.register(other);
		String found = describe(client, WORLD);
		MinecraftForge.EVENT_BUS.unregister(other);
		check(GL11.glGetFloat(GL11.GL_FOG_DENSITY) == OtherFog.DENSITY && found.equals("from 1.25 to 5.0"), "another mod's fog should stay, but was "
				+ found + " and " + GL11.glGetFloat(GL11.GL_FOG_DENSITY) + " thick");
	}

	private static void checkClouds(final Minecraft client) {
		int clouds = client.gameSettings.clouds;
		int distance = client.gameSettings.renderDistanceChunks;
		client.gameSettings.clouds = 2;
		client.gameSettings.renderDistanceChunks = 8;
		int[] drawn = new int[1];
		client.theWorld.provider.setCloudRenderer(new IRenderHandler() {
			@Override
			public void render(final float partialTicks, final WorldClient world, final Minecraft minecraft) {
				drawn[0]++;
			}
		});
		for (GameVersion version : Features.WATER_FOG.versions()) {
			Settings.chooseNow(Features.WATER_FOG, version);
			drawn[0] = 0;
			Internals.call(RENDER_CLOUDS, client.entityRenderer, client.renderGlobal, 1.0F, 2);
			check(drawn[0] == (version == GameVersion.V26_4_1 ? 0 : 1), "the clouds were drawn " + drawn[0] + " times under water in " + version.id());
		}
		client.theWorld.provider.setCloudRenderer(null);
		client.gameSettings.clouds = clouds;
		client.gameSettings.renderDistanceChunks = distance;
	}

	/** In a swamp, and at the border of one that ends right beside the player. */
	private static void checkSwamp(final ClientGameTestContext context) {
		byte[][] biomes = context.computeOnClient(client -> biomes(client.theWorld));
		context.runOnClient(client -> makeSwamps(client.theWorld, chunkX -> true));
		context.waitTick();
		context.runOnClient(client -> {
			for (float partialTicks : new float[] {0.0F, 0.5F, 1.0F}) {
				setUpFog(client, WORLD, partialTicks);
				expectFog(partialTicks + " ticks into a swamp", readFog(), -8.0, 96.0 * (1.0 - 0.15 * partialTicks));
			}
		});
		context.waitTick();
		context.runOnClient(client -> {
			expectFog("in a swamp", fog(client, WORLD), -8.0, 81.6);
			expectColor("in a swamp", color(client), 1.0, 1.0, 23.0 / 35.0);
			restore(client.theWorld, biomes);
			makeSwamps(client.theWorld, chunkX -> chunkX < 0);
		});
		context.waitTicks(2);
		context.runOnClient(client -> {
			double swamp = 7.25 / 16.0;
			float[] fog = fog(client, WORLD);
			LOGGER.info("Half a block from a swamp, the fog goes {}", describe(fog));
			expectFog("half a block from a swamp", fog, -8.0, 96.0 * (1.0 - 0.15 * swamp));
			restore(client.theWorld, biomes);
		});
		context.waitTicks(2);
	}

	private static byte[][] biomes(final WorldClient world) {
		byte[][] biomes = new byte[9][];
		for (int i = 0; i < biomes.length; i++) {
			biomes[i] = world.getChunkFromChunkCoords(i / 3 - 1, i % 3 - 1).getBiomeArray().clone();
		}
		return biomes;
	}

	private static void restore(final WorldClient world, final byte[][] biomes) {
		for (int i = 0; i < biomes.length; i++) {
			world.getChunkFromChunkCoords(i / 3 - 1, i % 3 - 1).setBiomeArray(biomes[i].clone());
		}
	}

	private static void makeSwamps(final WorldClient world, final IntPredicate isSwamp) {
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				if (isSwamp.test(x)) {
					Arrays.fill(world.getChunkFromChunkCoords(x, z).getBiomeArray(), (byte) SWAMP);
				}
			}
		}
	}

	/** What the game itself has set up for its last picture. */
	private static void checkFrames(final ClientGameTestContext context) {
		for (GameVersion version : Features.WATER_FOG.versions()) {
			Settings.choose(context, Features.WATER_FOG, version);
			context.takeScreenshot("version-water-fog-" + version.id());
			int mode = context.computeOnClient(client -> GL11.glGetInteger(GL11.GL_FOG_MODE));
			check(mode == (version == GameVersion.V26_4_1 ? GL11.GL_LINEAR : GL11.GL_EXP), "the last picture under water had the fog " + mode + " in " + version.id());
		}
	}

	// What the game sets up

	/** Where the fog starts and ends, or how thick it is. */
	private static float[] fog(final Minecraft client, final int pass) {
		setUpFog(client, pass, 1.0F);
		return readFog();
	}

	private static void setUpFog(final Minecraft client, final int pass, final float partialTicks) {
		Internals.set(client.entityRenderer, EntityRenderer.class, "farPlaneDistance", VIEW_DISTANCE);
		Internals.call(SETUP_FOG, client.entityRenderer, pass, partialTicks);
	}

	private static float[] readFog() {
		return GL11.glGetInteger(GL11.GL_FOG_MODE) == GL11.GL_LINEAR
				? new float[] {GL11.glGetFloat(GL11.GL_FOG_START), GL11.glGetFloat(GL11.GL_FOG_END)} : new float[] {GL11.glGetFloat(GL11.GL_FOG_DENSITY)};
	}

	private static String describe(final Minecraft client, final int pass) {
		return describe(fog(client, pass));
	}

	private static String describe(final float[] fog) {
		return fog.length == 2 ? "from " + fog[0] + " to " + fog[1] : String.format("%.2f thick", fog[0]);
	}

	/** The color of the fog, half in the dark. */
	private static float[] color(final Minecraft client) {
		for (String light : new String[] {"fogColor1", "fogColor2"}) {
			Internals.set(client.entityRenderer, EntityRenderer.class, light, LIGHT);
		}
		Internals.call(UPDATE_FOG_COLOR, client.entityRenderer, 1.0F);
		FloatBuffer cleared = BufferUtils.createFloatBuffer(16);
		GL11.glGetFloat(GL11.GL_COLOR_CLEAR_VALUE, cleared);
		return new float[] {cleared.get(0), cleared.get(1), cleared.get(2)};
	}

	private static void expectFog(final String when, final float[] fog, final double start, final double end) {
		check(fog.length == 2 && Math.abs(fog[0] - start) < PRECISION && Math.abs(fog[1] - end) < PRECISION, "the fog " + when
				+ " should go from " + start + " to " + end + ", but goes " + describe(fog));
	}

	private static void expectColor(final String when, final float[] color, final double red, final double green, final double blue) {
		check(Math.abs(color[0] - red) < PRECISION && Math.abs(color[1] - green) < PRECISION && Math.abs(color[2] - blue) < PRECISION, "the color of the"
				+ " fog " + when + " should be " + red + " " + green + " " + blue + ", was " + Arrays.toString(color));
	}

	/** Another mod that decides how thick the fog is. */
	public static final class OtherFog {
		private static final float DENSITY = 0.3F;

		@SubscribeEvent
		public void onFog(final EntityViewRenderEvent.FogDensity event) {
			event.density = DENSITY;
			event.setCanceled(true);
		}
	}
}
