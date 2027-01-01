package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.fog.TerrainFog;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.Arrays;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.init.Blocks;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.client.IRenderHandler;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.opengl.GL11;

/** Checks the fog of the air, of the Nether and the End, and of lava, and how dark it gets, with both versions of each. */
final class VersionFogGameTest implements ClientGameTest {
	private static final double X = 0.5;
	private static final double Y = Course.GROUND + 3.0;
	private static final double Z = 0.5;
	private static final int NETHER = -1;
	private static final int END = 1;
	private static final float[] DISTANCES = {32.0F, 128.0F, 256.0F, 1024.0F};
	private static final double PRECISION = 1.0E-3;
	/** The fog of rain comes and goes by a part of what is missing, so a little stays to be missing. */
	private static final double RAIN_PRECISION = 0.01;
	private static final int RAINY_TICKS = 40;
	/** Until what follows something else by a fifth of the way, or a tenth, has come as near as can be told. */
	private static final int SETTLED_TICKS = 100;
	/** How close the fog of rain is to what it should be by then. */
	private static final double SETTLED = 1.0E-6;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		course.hover(X, Y, Z, 0.0F);
		int distance = context.computeOnClient(client -> client.gameSettings.renderDistanceChunks);
		context.runOnClient(VersionFogGameTest::checkDistance);
		context.runOnClient(VersionFogGameTest::checkFarThings);
		checkRain(context);
		context.runOnClient(VersionFogGameTest::checkDimensions);
		context.runOnClient(VersionFogGameTest::checkLava);
		checkSpectatedLava(context);
		checkDarkness(context);
		checkPictures(context);
		context.runOnClient(client -> client.gameSettings.renderDistanceChunks = distance);
		context.leaveWorld();
	}

	private static void choose(final Feature feature, final boolean isNewer) {
		Settings.chooseNow(feature, isNewer ? GameVersion.V26_4_1 : GameVersion.VANILLA);
	}

	private static TerrainFog terrain() {
		return ClientProxy.worldFog().terrain();
	}

	/** Expects a fog for the world, and one that hides its ends from the blocks, or none if {@code far} is null. */
	private static void expect(final String when, final Minecraft client, final float distance, final double[] air, final double[] far) {
		Fog.expect(when, Fog.of(client, Fog.WORLD, distance), air[0], air[1]);
		check(terrain().isUsed() == (far != null), when + ", the blocks should " + (far == null ? "not " : "") + "have a fog of their own");
		if (far != null) {
			check(Math.abs(terrain().start() - far[0]) < PRECISION && Math.abs(terrain().end() - far[1]) < PRECISION, when + ", the world should end from "
					+ far[0] + " to " + far[1] + ", but does from " + terrain().start() + " to " + terrain().end());
		}
	}

	private static double[] range(final double start, final double end) {
		return new double[] {start, end};
	}

	// Fog in the Distance

	private static void checkDistance(final Minecraft client) {
		int clouds = client.gameSettings.clouds;
		int chunks = client.gameSettings.renderDistanceChunks;
		client.gameSettings.clouds = 2;
		client.gameSettings.renderDistanceChunks = 8;
		float[][] ofClouds = new float[1][];
		client.theWorld.provider.setCloudRenderer(new IRenderHandler() {
			@Override
			public void render(final float partialTicks, final WorldClient world, final Minecraft minecraft) {
				ofClouds[0] = Fog.read();
			}
		});
		// A tenth of the distance, but at least 4 blocks and at most 64.
		double[] starts = {28.0, 115.2, 230.4, 960.0};
		for (boolean isNewer : new boolean[] {false, true}) {
			choose(Features.DISTANCE_FOG, isNewer);
			for (int i = 0; i < DISTANCES.length; i++) {
				float distance = DISTANCES[i];
				String when = "for a view of " + distance + " blocks in " + (isNewer ? "26.4.1" : "1.8.9");
				if (isNewer) {
					expect(when, client, distance, range(0.0, 1024.0), range(starts[i], distance));
				} else {
					expect(when, client, distance, range(distance * 0.75, distance), null);
				}
				LOGGER.info("The fog {} goes {}, and the blocks have {}", when, Fog.describe(Fog.read()),
						terrain().isUsed() ? "another from " + terrain().start() + " to " + terrain().end() : "no other");
				Fog.expect("of the sky " + when, Fog.of(client, Fog.SKY, distance), 0.0, isNewer ? Math.min(distance, 512.0) : distance);
				check(!terrain().isUsed(), "the blocks' fog should not be used for the sky");
				Internals.set(client.entityRenderer, EntityRenderer.class, "farPlaneDistance", distance);
				ofClouds[0] = null;
				Fog.drawClouds(client);
				Fog.expect("of the clouds " + when, ofClouds[0], distance * 0.75, distance);
			}
		}
		choose(Features.DISTANCE_FOG, false);
		client.theWorld.provider.setCloudRenderer(null);
		client.gameSettings.clouds = clouds;
		client.gameSettings.renderDistanceChunks = chunks;
	}

	/** Entities and chests have the thicker one of the two fogs, too. */
	private static void checkFarThings(final Minecraft client) {
		float[][] seen = new float[1][];
		RenderManager entities = client.getRenderManager();
		entities.entityRenderMap.put(SeenEntity.class, new Render<SeenEntity>(entities) {
			@Override
			public void doRender(final SeenEntity entity, final double x, final double y, final double z, final float yaw, final float partialTicks) {
				seen[0] = Fog.read();
			}

			@Override
			protected ResourceLocation getEntityTexture(final SeenEntity entity) {
				return null;
			}
		});
		TileEntityRendererDispatcher blocks = TileEntityRendererDispatcher.instance;
		blocks.mapSpecialRenderers.put(SeenBlockEntity.class, new TileEntitySpecialRenderer<SeenBlockEntity>() {
			@Override
			public void renderTileEntityAt(final SeenBlockEntity entity, final double x, final double y, final double z, final float partialTicks,
					final int damage) {
				seen[0] = Fog.read();
			}
		});
		SeenEntity entity = new SeenEntity(client.theWorld);
		TileEntity block = new SeenBlockEntity();
		block.setWorldObj(client.theWorld);
		for (boolean isNewer : new boolean[] {false, true}) {
			choose(Features.DISTANCE_FOG, isNewer);
			for (double away : new double[] {30.0, 57.7, 58.5, 63.0}) {
				String when = away + " blocks away in " + (isNewer ? "26.4.1" : "1.8.9");
				// The fog of the air has a thickness of 58.5 / 1024 there, and the other one of 0.9 / 6.4.
				double[] expected = !isNewer ? range(48.0, 64.0) : away < 58.0 ? range(0.0, 1024.0) : range(57.6, 64.0);
				float[] before = Fog.of(client, Fog.WORLD, 64.0F);
				entities.doRenderEntity(entity, 0.0, away * 0.6, away * 0.8, 0.0F, 1.0F, true);
				Fog.expect("of an entity " + when, seen[0], expected[0], expected[1]);
				Fog.expect("after an entity " + when, Fog.read(), before[0], before[1]);
				blocks.renderTileEntityAt(block, away * 0.6, 0.0, away * 0.8, 1.0F, -1);
				Fog.expect("of a chest " + when, seen[0], expected[0], expected[1]);
				Fog.expect("after a chest " + when, Fog.read(), before[0], before[1]);
			}
		}
		choose(Features.DISTANCE_FOG, false);
		entities.entityRenderMap.remove(SeenEntity.class);
		blocks.mapSpecialRenderers.remove(SeenBlockEntity.class);
	}

	// Fog in the Rain

	private static void checkRain(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			choose(Features.RAIN_FOG, true);
			client.theWorld.setRainStrength(1.0F);
		});
		int begin = context.computeOnClient(client -> client.thePlayer.ticksExisted);
		StringBuilder rains = new StringBuilder();
		int offset = 0;
		for (int ticks = 0; ticks < RAINY_TICKS; ticks = context.computeOnClient(client -> client.thePlayer.ticksExisted) - begin) {
			context.waitTick();
			int now = context.computeOnClient(client -> client.thePlayer.ticksExisted) - begin;
			double rain = context.computeOnClient(VersionFogGameTest::rain);
			if (rains.length() == 0) {
				offset = (int) Math.round(Math.log(1.0 - rain) / Math.log(0.8)) - now;
				check(Math.abs(offset) <= 1, "the fog of rain should start with it, but is " + rain + " after " + now + " ticks");
			}
			double before = 1.0 - Math.pow(0.8, now + offset - 1);
			double after = 1.0 - Math.pow(0.8, now + offset);
			rains.append(String.format(" %.3f", rain));
			context.runOnClient(client -> {
				checkRain(client, "after " + now + " ticks of rain", after, 1.0F);
				checkRain(client, "after " + (now - 0.75) + " ticks of rain", before + (after - before) * 0.25, 0.25F);
			});
		}
		LOGGER.info("How much of the fog of rain there is in its first ticks:{}", rains);

		Biomes biomes = context.computeOnClient(client -> new Biomes(client.theWorld));
		BlockPos eyes = context.computeOnClient(client -> new BlockPos(client.thePlayer.getPositionEyes(1.0F)));
		for (int light : new int[] {15, 11, 8, 3}) {
			for (BiomeGenBase biome : new BiomeGenBase[] {BiomeGenBase.desert, BiomeGenBase.icePlains, BiomeGenBase.plains}) {
				context.runOnClient(client -> {
					biomes.set(biome, x -> true);
				});
				double expected = Math.max(0.0, (light - 8) / 7.0) * (biome == BiomeGenBase.desert ? 0.5 : 1.0);
				// The game looks for wrong light now and then, and the fog needs some time to get over that.
				for (int i = 0; i < SETTLED_TICKS
						|| i < 4 * SETTLED_TICKS && Math.abs(context.computeOnClient(VersionFogGameTest::rain) - expected) > SETTLED; i++) {
					context.runOnClient(client -> client.theWorld.setLightFor(EnumSkyBlock.SKY, eyes, light));
					context.waitTick();
				}
				context.runOnClient(client -> checkRain(client, "in a " + biome.biomeName + " with " + light + " of the sky's light", expected, 1.0F));
			}
		}
		context.runOnClient(client -> {
			biomes.restore();
			client.theWorld.setLightFor(EnumSkyBlock.SKY, eyes, 15);
			client.theWorld.setRainStrength(0.0F);
		});
		context.waitTicks(SETTLED_TICKS);
		context.runOnClient(client -> {
			checkRain(client, "after the rain", 0.0, 1.0F);
			choose(Features.RAIN_FOG, false);
		});
	}

	/** How much of the fog of rain there is, from 0 to 1. */
	private static double rain(final Minecraft client) {
		choose(Features.DISTANCE_FOG, true);
		return Fog.of(client, Fog.WORLD, 128.0F)[0] / -160.0;
	}

	private static void checkRain(final Minecraft client, final String when, final double rain, final float partialTicks) {
		choose(Features.DISTANCE_FOG, true);
		float[] air = Fog.of(client, Fog.WORLD, 128.0F, partialTicks);
		check(Math.abs(air[0] + 160.0 * rain) < RAIN_PRECISION && Math.abs(air[1] - 1024.0 + 256.0 * rain) < RAIN_PRECISION, "the fog " + when + " should go from "
				+ -160.0 * rain + " to " + (1024.0 - 256.0 * rain) + ", but goes " + Fog.describe(air));
		check(Math.abs(terrain().start() - 115.2) < PRECISION, "the world's end should start at 115.2 " + when);
		choose(Features.DISTANCE_FOG, false);
		float[] fog = Fog.of(client, Fog.WORLD, 128.0F, partialTicks);
		if (rain < 1.0E-6) {
			Fog.expect(when + " with 1.8.9's distance", fog, 96.0, 128.0);
			return;
		}
		// Of the full fog of rain, which has this thickness at some distance, there is a part.
		for (double away : new double[] {0.0, 50.0, 90.0}) {
			double full = (away + 160.0 * rain) / (1024.0 - 256.0 * rain + 160.0 * rain);
			double is = (away - fog[0]) / (fog[1] - fog[0]);
			check(Math.abs(is - full * rain) < 1.0E-4, "the fog " + when + " with 1.8.9's distance should be " + full * rain + " thick " + away
					+ " blocks away, but is " + is);
		}
		check(terrain().isUsed() && terrain().start() == 96.0F && terrain().end() == 128.0F, "the world should end where it does in 1.8.9 " + when);
	}

	// Fog in the Nether and the End

	private static void checkDimensions(final Minecraft client) {
		World world = client.theWorld;
		WorldProvider real = world.provider;
		EntityDragon dragon = new EntityDragon(world);
		for (int dimension : new int[] {NETHER, END}) {
			Scenery.enter(world, dimension);
			for (boolean hasDragon : dimension == END ? new boolean[] {false, true} : new boolean[] {false}) {
				if (hasDragon) {
					world.loadedEntityList.add(dragon);
				}
				ClientProxy.worldFog().tick(client);
				String when = (dimension == END ? "in the End" : "in the Nether") + (hasDragon ? " with a dragon" : "");
				checkDimension(client, when, dimension == NETHER || hasDragon);
			}
			world.loadedEntityList.remove(dragon);
		}
		Scenery.setProvider(world, real);
		ClientProxy.worldFog().tick(client);
		choose(Features.NETHER_FOG, false);
		choose(Features.DISTANCE_FOG, false);
	}

	private static void checkDimension(final Minecraft client, final String when, final boolean isThick) {
		for (boolean isFar : new boolean[] {false, true}) {
			choose(Features.DISTANCE_FOG, isFar);
			String how = when + (isFar ? " with 26.4.1's distance" : "");
			choose(Features.NETHER_FOG, false);
			expect(how + " in 1.8.9", client, 32.0F, range(1.6, 16.0), null);
			expect(how + " in 1.8.9", client, 256.0F, range(12.8, 96.0), null);
			choose(Features.NETHER_FOG, true);
			double nearStart = isFar ? 28.0 : 24.0;
			double farStart = isFar ? 230.4 : 192.0;
			if (isThick) {
				// The Nether's fog starts at 10 blocks. The End has none, so that of the dragon starts at the camera.
				double start = when.endsWith("dragon") ? 0.0 : 10.0;
				expect(how + " in 26.4.1", client, 32.0F, range(start, 96.0), range(nearStart, 32.0));
				expect(how + " in 26.4.1", client, 256.0F, range(start, 96.0), null);
			} else if (isFar) {
				expect(how + " in 26.4.1", client, 32.0F, range(0.0, 1024.0), range(nearStart, 32.0));
				expect(how + " in 26.4.1", client, 256.0F, range(0.0, 1024.0), range(farStart, 256.0));
			} else {
				expect(how + " in 26.4.1", client, 32.0F, range(nearStart, 32.0), null);
				expect(how + " in 26.4.1", client, 256.0F, range(farStart, 256.0), null);
			}
			LOGGER.info("The fog {} goes {} for 16 chunks in 26.4.1", how, Fog.describe(Fog.read()));
		}
		boolean isDragon = when.endsWith("dragon");
		Fog.expect("of the sky " + when, Fog.of(client, Fog.SKY, 256.0F), 0.0, isDragon ? 96.0 : 256.0);
	}

	// Fog in Lava

	private static void checkLava(final Minecraft client) {
		EntityPlayerSP player = client.thePlayer;
		BlockPos eyes = new BlockPos(player.getPositionEyes(1.0F));
		client.theWorld.setBlockState(eyes, Blocks.lava.getDefaultState());
		for (boolean isNewer : new boolean[] {false, true}) {
			choose(Features.LAVA_FOG, isNewer);
			String when = "in lava in " + (isNewer ? "26.4.1" : "1.8.9");
			checkLava(client, when, isNewer ? range(0.25, 1.0) : range(2.0, 0.0));
			player.addPotionEffect(new PotionEffect(Potion.fireResistance.id, 1000));
			checkLava(client, "with Fire Resistance " + when, isNewer ? range(0.0, 5.0) : range(2.0, 0.0));
			player.removePotionEffect(Potion.fireResistance.id);
			player.addPotionEffect(new PotionEffect(Potion.blindness.id, 1000));
			checkLava(client, "of a blind player " + when, isNewer ? range(0.25, 1.0) : range(1.25, 5.0));
			float[] blind = Fog.color(client);
			player.removePotionEffect(Potion.blindness.id);
			float[] dim = Fog.color(client);
			LOGGER.info("The color of the fog {} is {} in the dark, and {} for a blind player", when, Arrays.toString(dim), Arrays.toString(blind));
			if (isNewer) {
				Fog.expectColor(when, dim, 0.6, 0.1, 0.0);
				Fog.expectColor("of a blind player " + when, blind, 0.6, 0.1, 0.0);
			} else {
				Fog.expectColor(when, dim, 0.6 * Fog.LIGHT, 0.1 * Fog.LIGHT, 0.0);
				Fog.expectColor("of a blind player " + when, blind, 0.0, 0.0, 0.0);
			}
			Scenery.setBoss(client, 1.0F);
			Fog.expectColor("near a boss " + when, Fog.color(client, 1.0F), 0.6 * 0.7, 0.1 * 0.6, 0.0);
			Scenery.setBoss(client, 0.0F);
		}
		VersionWaterFogGameTest.OtherFog other = new VersionWaterFogGameTest.OtherFog();
		MinecraftForge.EVENT_BUS.register(other);
		Fog.of(client, Fog.WORLD, 128.0F);
		MinecraftForge.EVENT_BUS.unregister(other);
		check(Math.abs(GL11.glGetFloat(GL11.GL_FOG_DENSITY) - 0.3F) < PRECISION, "another mod's fog in lava should stay");
		choose(Features.LAVA_FOG, false);
		client.theWorld.setBlockState(eyes, Blocks.air.getDefaultState());
	}

	/** @param expected where the fog starts and ends, or how thick it is and 0 */
	private static void checkLava(final Minecraft client, final String when, final double[] expected) {
		float[] fog = Fog.of(client, Fog.WORLD, 128.0F);
		if (expected[1] == 0.0) {
			check(fog.length == 1 && fog[0] == expected[0], "the fog " + when + " should be " + expected[0] + " thick, but goes " + Fog.describe(fog));
			return;
		}
		Fog.expect(when, fog, expected[0], expected[1]);
		check(!terrain().isUsed(), when + ", the blocks should not have a fog of their own");
		Fog.expect("of the sky " + when, Fog.of(client, Fog.SKY, 128.0F), 0.0, expected[1] == 5.0 && expected[0] > 0.0 ? 4.0 : expected[1]);
	}

	private static void checkSpectatedLava(final ClientGameTestContext context) {
		context.runOnServer(server -> GameRuleValues.player(server).setGameType(WorldSettings.GameType.SPECTATOR));
		context.waitFor("the player to be a spectator", client -> client.thePlayer.isSpectator());
		context.runOnClient(client -> {
			BlockPos eyes = new BlockPos(client.thePlayer.getPositionEyes(1.0F));
			client.theWorld.setBlockState(eyes, Blocks.lava.getDefaultState());
			checkLava(client, "of a spectator in lava in 1.8.9", range(2.0, 0.0));
			choose(Features.LAVA_FOG, true);
			checkLava(client, "of a spectator in lava in 26.4.1", range(-8.0, 64.0));
			choose(Features.LAVA_FOG, false);
			client.theWorld.setBlockState(eyes, Blocks.air.getDefaultState());
		});
		context.runOnServer(server -> GameRuleValues.player(server).setGameType(WorldSettings.GameType.CREATIVE));
		context.waitFor("the player to be no spectator", client -> !client.thePlayer.isSpectator());
	}

	// Fog in the Dark

	private static void checkDarkness(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			client.gameSettings.renderDistanceChunks = 8;
			client.thePlayer.capabilities.isFlying = true;
		});
		for (int light : new int[] {15, 0}) {
			for (GameVersion version : Features.DARK_FOG.versions()) {
				Settings.choose(context, Features.DARK_FOG, version);
				// While a chunk is new, the game goes through its blocks and corrects their light.
				for (int tick = 0; tick < SETTLED_TICKS; tick++) {
					context.runOnClient(client -> {
						BlockPos feet = new BlockPos(client.thePlayer);
						client.theWorld.setLightFor(EnumSkyBlock.SKY, feet, light);
						client.theWorld.setLightFor(EnumSkyBlock.BLOCK, feet, 0);
					});
					context.waitTick();
				}
				context.runOnClient(client -> {
					double expected = light == 15 || version == GameVersion.V26_4_1 ? 1.0 : version == GameVersion.V1_7_10 ? 0.5 : 0.25;
					float[] now = Fog.colorNow(client);
					Settings.chooseNow(Features.DARK_FOG, GameVersion.VANILLA);
					float[] bright = Fog.color(client, 1.0F);
					LOGGER.info("The color of the fog with a light of {} is {} in {}, and {} in full light", light, Arrays.toString(now), version.id(),
							Arrays.toString(bright));
					check(bright[2] > 0.5F, "the fog should be bright by day, but is " + Arrays.toString(bright));
					Fog.expectColor("with a light of " + light + " in " + version.id(), now, bright[0] * expected, bright[1] * expected, bright[2] * expected);
				});
			}
		}
		context.runOnClient(client -> client.theWorld.setLightFor(EnumSkyBlock.SKY, new BlockPos(client.thePlayer), 15));
	}

	// What is seen

	/** Takes pictures of the flat ground and compares the thickness of the fog over each piece of it with 26.4.1's formula. */
	private static void checkPictures(final ClientGameTestContext context) {
		context.runOnClient(client -> client.gameSettings.renderDistanceChunks = 4);
		context.waitTicks(20);
		context.waitFor("the chunks around", client -> ((Set<?>) Internals.get(client.renderGlobal, RenderGlobal.class, "chunksToUpdate")).isEmpty());
		context.waitTicks(20);
		context.runOnClient(client -> {
			// The rain itself would hide the ground.
			client.theWorld.provider.setWeatherRenderer(new IRenderHandler() {
				@Override
				public void render(final float partialTicks, final WorldClient world, final Minecraft minecraft) {
				}
			});
			for (float yaw : new float[] {0.0F, 37.0F}) {
				FogPicture picture = new FogPicture(client, yaw);
				choose(Features.DISTANCE_FOG, true);
				picture.check("26.4.1's fog in the distance", seen -> Math.max(seen.away / 1024.0, (seen.flat - 57.6) / 6.4), 57.6, 64.0);
				client.theWorld.setRainStrength(1.0F);
				choose(Features.RAIN_FOG, true);
				for (int i = 0; i < SETTLED_TICKS; i++) {
					ClientProxy.worldFog().tick(client);
				}
				// From where that of the distance is the thicker one.
				picture.check("26.4.1's fog in the rain", seen -> Math.max((seen.away + 160.0) / 928.0, (seen.flat - 57.6) / 6.4), 59.1, 64.0);
				choose(Features.DISTANCE_FOG, false);
				picture.check("26.4.1's fog in the rain with 1.8.9's distance", seen -> Math.max((seen.away + 160.0) / 928.0, (seen.flat - 48.0) / 16.0), 51.7, 64.0);
				choose(Features.RAIN_FOG, false);
				client.theWorld.setRainStrength(0.0F);
				for (int i = 0; i < SETTLED_TICKS; i++) {
					ClientProxy.worldFog().tick(client);
				}
			}
			client.theWorld.provider.setWeatherRenderer(null);
		});
	}

	/** An entity that only looks at the fog. */
	private static final class SeenEntity extends EntitySnowball {
		private SeenEntity(final World world) {
			super(world);
		}
	}

	/** The same as a block. */
	private static final class SeenBlockEntity extends TileEntity {
		@Override
		public Block getBlockType() {
			return Blocks.chest;
		}

		@Override
		public int getBlockMetadata() {
			return 0;
		}
	}
}
