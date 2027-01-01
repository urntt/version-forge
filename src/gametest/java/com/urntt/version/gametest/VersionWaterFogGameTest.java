package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.PosedPlayer;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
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
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GLContext;
import org.lwjgl.opengl.NVFogDistance;

/** Reads the fog that the game sets up under water: while the eyes get used to it, in swamps, and with what else changes it. */
final class VersionWaterFogGameTest implements ClientGameTest {
	private static final double X = 0.5;
	private static final double Y = Course.GROUND + 1.0;
	private static final double Z = 0.5;
	private static final BlockPos LOW = new BlockPos(-3, Course.GROUND, -3);
	private static final BlockPos HIGH = new BlockPos(3, Course.GROUND + 4, 3);
	/** Out of the water, and near enough for the server to take the way there. */
	private static final double ABOVE = 8.0;
	private static final float VIEW_DISTANCE = 128.0F;
	private static final double PRECISION = 1.0E-3;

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
				found[i] = describe(client, Fog.WORLD) + ", " + Arrays.toString(Fog.color(client));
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
			float[] fog = context.computeOnClient(client -> fog(client, Fog.WORLD));
			if (now % 25 == 0) {
				ends.append(' ').append(now).append(": ").append(fog[1]);
			}
			check(Math.abs(fog[0] + 8.0) < PRECISION && Math.abs(fog[1] - 96.0 * Math.max(0.25, vision)) < PRECISION, "after " + now
					+ " ticks under water the fog should end after " + 96.0 * Math.max(0.25, vision) + " blocks, but goes " + Fog.describe(fog));
			if (now == 100) {
				context.runOnClient(client -> {
					Fog.expectColor("after 100 ticks under water", Fog.color(client), 17.0 / 255.0, 17.0 / 255.0, 173.4 / 255.0);
					client.thePlayer.addPotionEffect(new PotionEffect(Potion.nightVision.id, 1000));
					Fog.expectColor("after 100 ticks under water with night vision", Fog.color(client), 17.0 / 255.0, 17.0 / 255.0, 173.4 / 255.0);
					client.thePlayer.removePotionEffect(Potion.nightVision.id);
				});
			}
		}
		LOGGER.info("The fog under water ends after these blocks:{}", ends);

		context.runOnServer(server -> GameRuleValues.player(server).setGameType(WorldSettings.GameType.SPECTATOR));
		context.waitFor("the player to be a spectator", client -> client.thePlayer.isSpectator());
		context.waitTicks(49);
		context.runOnClient(client -> {
			Fog.expect("once a spectator is used to the water", fog(client, Fog.WORLD), -8.0, 96.0);
			Fog.expect("in the sky", fog(client, Fog.SKY), 0.0, 96.0);
			Fog.expectColor("once a spectator is used to the water", Fog.color(client), 5.0 / 51.0, 5.0 / 51.0, 1.0);
			if (GLContext.getCapabilities().GL_NV_fog_distance) {
				GL11.glFogi(NVFogDistance.GL_FOG_DISTANCE_MODE_NV, NVFogDistance.GL_EYE_PLANE_ABSOLUTE_NV);
				fog(client, Fog.WORLD);
				check(GL11.glGetInteger(NVFogDistance.GL_FOG_DISTANCE_MODE_NV) == NVFogDistance.GL_EYE_RADIAL_NV, "the fog should be as far on all sides");
			}
			Fog.expect("where the world ends earlier", Fog.of(client, Fog.WORLD, 48.0F), -8.0, 48.0);
		});
	}

	/** For how many ticks the player's eyes have been in the water that has just appeared, which are few. */
	private static int ticksUnderWater(final ClientGameTestContext context) {
		float blue = context.computeOnClient(client -> {
			check(((PosedPlayer) client.thePlayer).version$areEyesInWater(), "the player's eyes should be in the water");
			// Its first 42 ticks look the same, so the color tells.
			return Fog.color(client)[2];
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
		context.runOnClient(client -> Fog.expect("a tick after 20 ticks out of the water", fog(client, Fog.WORLD), -8.0, 96.0 * (0.6 + 0.4 * 310.0 / 500.0)));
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
				fogs[i] = describe(client, Fog.WORLD);
				colors[i] = Fog.color(client);
			}
			player.removePotionEffect(Potion.waterBreathing.id);
			String expected = newer ? "[from -8.0 to 96.0, from -8.0 to 96.0, from -8.0 to 96.0]"
					: version == GameVersion.V1_7_10 ? "[0.10 thick, 0.01 thick, 0.05 thick]" : "[0.10 thick, 0.01 thick, 0.01 thick]";
			LOGGER.info("Under water with nothing, Respiration III, and Water Breathing in {}, the fog is {}, and its color {}", version.id(),
					Arrays.toString(fogs), Arrays.deepToString(colors));
			check(Arrays.toString(fogs).equals(expected), "the fog should be " + expected + ", was " + Arrays.toString(fogs));
			if (newer) {
				for (float[] color : colors) {
					Fog.expectColor("in 26.4.1", color, 5.0 / 51.0, 5.0 / 51.0, 1.0);
				}
			} else {
				Fog.expectColor("in " + version.id(), colors[0], 0.02 * Fog.LIGHT, 0.02 * Fog.LIGHT, 0.2 * Fog.LIGHT);
				Fog.expectColor("with Respiration III in " + version.id(), colors[1], 0.62 * Fog.LIGHT, 0.62 * Fog.LIGHT, 0.8 * Fog.LIGHT);
				double added = version == GameVersion.V1_7_10 ? 0.0 : 0.6;
				Fog.expectColor("with Water Breathing in " + version.id(), colors[2], (0.02 + added) * Fog.LIGHT, (0.02 + added) * Fog.LIGHT, (0.2 + added) * Fog.LIGHT);
			}
		}
	}

	/** Blindness and the fog of another mod come before that of the water. */
	private static void checkOrder(final Minecraft client) {
		client.thePlayer.addPotionEffect(new PotionEffect(Potion.blindness.id, 1000));
		Fog.expect("of a blind player", fog(client, Fog.WORLD), 1.25, 5.0);
		Fog.expectColor("of a blind player", Fog.color(client), 0.0, 0.0, 0.0);
		client.thePlayer.removePotionEffect(Potion.blindness.id);
		OtherFog other = new OtherFog();
		MinecraftForge.EVENT_BUS.register(other);
		String found = describe(client, Fog.WORLD);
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
			Fog.drawClouds(client);
			check(drawn[0] == (version == GameVersion.V26_4_1 ? 0 : 1), "the clouds were drawn " + drawn[0] + " times under water in " + version.id());
		}
		client.theWorld.provider.setCloudRenderer(null);
		client.gameSettings.clouds = clouds;
		client.gameSettings.renderDistanceChunks = distance;
	}

	/** In a swamp, and at the border of one that ends right beside the player. */
	private static void checkSwamp(final ClientGameTestContext context) {
		Biomes biomes = context.computeOnClient(client -> new Biomes(client.theWorld));
		context.runOnClient(client -> biomes.set(BiomeGenBase.swampland, chunkX -> true));
		context.waitTick();
		context.runOnClient(client -> {
			for (float partialTicks : new float[] {0.0F, 0.5F, 1.0F}) {
				Fog.expect(partialTicks + " ticks into a swamp", Fog.of(client, Fog.WORLD, VIEW_DISTANCE, partialTicks), -8.0, 96.0 * (1.0 - 0.15 * partialTicks));
			}
		});
		context.waitTick();
		context.runOnClient(client -> {
			Fog.expect("in a swamp", fog(client, Fog.WORLD), -8.0, 81.6);
			Fog.expectColor("in a swamp", Fog.color(client), 1.0, 1.0, 23.0 / 35.0);
			biomes.restore();
			biomes.set(BiomeGenBase.swampland, chunkX -> chunkX < 0);
		});
		context.waitTicks(2);
		context.runOnClient(client -> {
			double swamp = 7.25 / 16.0;
			float[] fog = fog(client, Fog.WORLD);
			LOGGER.info("Half a block from a swamp, the fog goes {}", Fog.describe(fog));
			Fog.expect("half a block from a swamp", fog, -8.0, 96.0 * (1.0 - 0.15 * swamp));
			biomes.restore();
		});
		context.waitTicks(2);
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

	/** Where the fog starts and ends, or how thick it is. */
	private static float[] fog(final Minecraft client, final int pass) {
		return Fog.of(client, pass, VIEW_DISTANCE);
	}

	private static String describe(final Minecraft client, final int pass) {
		return Fog.describe(fog(client, pass));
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
