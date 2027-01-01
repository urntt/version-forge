package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.option.ChunkFade;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.sky.FarClouds;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.block.BlockButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.ViewFrustum;
import net.minecraft.client.renderer.chunk.ChunkCompileTaskGenerator;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IWorldAccess;
import net.minecraft.world.SpawnerAnimals;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraftforge.client.IRenderHandler;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.util.vector.Matrix4f;

/** The options for how far clouds, rain, and what happens in the world go, and how new chunks appear. */
final class VersionWorldOptionsGameTest implements ClientGameTest {
	private static final double PRECISION = 1.0E-3;
	private static final int CHUNK = 16;
	private static final int WHITE = 255;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		course.stand(0.5, Course.GROUND, 0.5, 0.0F);
		int distance = context.computeOnClient(client -> client.gameSettings.renderDistanceChunks);
		try {
			context.runOnClient(VersionWorldOptionsGameTest::checkWeather);
			context.runOnClient(VersionWorldOptionsGameTest::checkCloudCorners);
			context.runOnClient(VersionWorldOptionsGameTest::checkCloudPlaces);
			context.runOnClient(VersionWorldOptionsGameTest::checkCloudPicture);
			takePictureOfClouds(context);
			checkSimulation(context);
			checkFade(context, course);
		} finally {
			context.runOnClient(client -> {
				client.gameSettings.renderDistanceChunks = distance;
				for (NewerOption option : NewerOption.values()) {
					ClientProxy.config().setOption(option, option.defaultValue());
				}
			});
		}
		context.leaveWorld();
	}

	private static void set(final NewerOption option, final int value) {
		ClientProxy.config().setOption(option, value);
	}

	// Rain and snow

	private static void checkWeather(final Minecraft client) {
		WorldClient world = client.theWorld;
		world.setRainStrength(1.0F);
		int particles = client.gameSettings.particleSetting;
		client.gameSettings.particleSetting = 0;
		// With each radius: how many columns of rain, and how many drops on the ground there are.
		int[][] expected = {{10, 441, 100}, {3, 49, 11}, {7, 225, 50}};
		for (int[] radius : expected) {
			checkWeather(client, true, radius[0], radius[1], radius[2]);
		}
		checkWeather(client, false, 10, 121, 25);
		checkWeather(client, false, 3, 49, 2);
		set(NewerOption.WEATHER_RADIUS, NewerOption.WEATHER_RADIUS.defaultValue());
		client.gameSettings.particleSetting = particles;
		world.setRainStrength(0.0F);
	}

	private static void checkWeather(final Minecraft client, final boolean isFancy, final int radius, final int columns, final int drops) {
		client.gameSettings.fancyGraphics = isFancy;
		set(NewerOption.WEATHER_RADIUS, radius);
		Method draw = Internals.method(EntityRenderer.class, "renderRainSnow", float.class);
		List<DrawnVertices.Vertex> rain = DrawnVertices.of(() -> Internals.call(draw, client.entityRenderer, 1.0F));
		List<double[]> fallen = new ArrayList<>();
		IWorldAccess listener = (IWorldAccess) Proxy.newProxyInstance(IWorldAccess.class.getClassLoader(), new Class<?>[] {IWorldAccess.class},
				(proxy, method, arguments) -> {
					// Only particles are told with a boolean in the second place.
					if (arguments != null && arguments.length > 2 && arguments[1] instanceof Boolean) {
						fallen.add(new double[] {(double) arguments[2], (double) arguments[4]});
					}
					return method.getName().equals("equals") ? proxy == arguments[0] : method.getName().equals("hashCode") ? (Object) 0 : null;
				});
		client.theWorld.addWorldAccess(listener);
		Internals.call(Internals.method(EntityRenderer.class, "addRainParticles"), client.entityRenderer);
		client.theWorld.removeWorldAccess(listener);
		client.gameSettings.fancyGraphics = true;
		double farthest = fallen.stream().mapToDouble(place -> Math.max(Math.abs(Math.floor(place[0])), Math.abs(Math.floor(place[1])))).max().orElse(-1.0);
		String what = "with a radius of " + radius + " and " + (isFancy ? "fancy" : "fast") + " graphics";
		LOGGER.info("There are {} columns of rain and {} drops up to {} blocks away {}", rain.size() / 4, fallen.size(), farthest, what);
		check(rain.size() == columns * 4, "there should be " + columns + " columns of rain " + what + ", but there are " + rain.size() / 4);
		check(fallen.size() == drops, "there should be " + drops + " drops " + what + ", but there are " + fallen.size());
		check(farthest < radius && farthest >= Math.min(radius, 10) / 3.0, "the drops should be up to " + (radius - 1) + " blocks away " + what + ", but were " + farthest);
	}

	// Clouds

	/** Every corner of the clouds has the opacity that belongs to how far away it is. */
	private static void checkCloudCorners(final Minecraft client) {
		int usual = client.gameSettings.clouds;
		double above = 128.0 - client.thePlayer.posY + 0.33;
		for (int style : new int[] {2, 1}) {
			client.gameSettings.clouds = style;
			for (int chunks : new int[] {10, 32, 128}) {
				set(NewerOption.CLOUD_DISTANCE, chunks);
				List<DrawnVertices.Vertex> corners = DrawnVertices.of(() -> client.renderGlobal.renderClouds(1.0F, 2));
				double distance = chunks * CHUNK;
				double farthest = 0.0;
				double worst = 0.0;
				for (DrawnVertices.Vertex corner : corners) {
					double away = Math.sqrt(corner.x * corner.x + (above + corner.y) * (above + corner.y) + corner.z * corner.z);
					worst = Math.max(worst, Math.abs(corner.alpha / (double) WHITE - 0.8 * Math.max(0.0, 1.0 - away / distance)));
					farthest = corner.alpha > 0 ? Math.max(farthest, away) : farthest;
				}
				String what = (style == 2 ? "fancy" : "fast") + " clouds within " + chunks + " chunks";
				LOGGER.info("The {} have {} corners, up to {} blocks away, whose opacity is off by {} at most", what, corners.size(), farthest, worst);
				check(!corners.isEmpty() && worst < 0.005, "the opacity of " + what + " is off by " + worst);
				check(farthest > distance * 0.8 && farthest < distance, what + " should be seen up to there, but are up to " + farthest + " blocks away");
				boolean hasSides = corners.stream().anyMatch(corner -> corner.y != corners.get(0).y);
				check(hasSides == (style == 2), what + " should " + (style == 2 ? "" : "not ") + "have sides");
				GlState after = new GlState();
				check(after.color[0] == 1.0F && after.color[2] == 1.0F && after.alpha == 1.0F, "the color should be white after " + what);
			}
			// Nothing is made anew for a camera that has hardly moved.
			check(DrawnVertices.of(() -> client.renderGlobal.renderClouds(1.0F, 2)).isEmpty(), "the same clouds should be drawn again");
		}
		client.gameSettings.clouds = usual;
		set(NewerOption.CLOUD_DISTANCE, 0);
	}

	/** Where the usual clouds stay, and how far the camera sees while clouds are drawn. */
	private static void checkCloudPlaces(final Minecraft client) {
		WorldClient world = client.theWorld;
		check(!FarClouds.areDrawn(client, 1.0F), "the usual clouds should be drawn without the option");
		set(NewerOption.CLOUD_DISTANCE, 128);
		check(FarClouds.areDrawn(client, 1.0F), "far clouds should be drawn with the option");
		BlockPos eyes = new BlockPos(client.thePlayer.getPositionEyes(1.0F));
		world.setBlockState(eyes, Blocks.water.getDefaultState());
		check(!FarClouds.areDrawn(client, 1.0F), "the usual clouds should be drawn in water");
		world.setBlockToAir(eyes);
		client.thePlayer.addPotionEffect(new PotionEffect(Potion.blindness.id, 100));
		check(!FarClouds.areDrawn(client, 1.0F), "the usual clouds should be drawn with blindness");
		client.thePlayer.removePotionEffectClient(Potion.blindness.id);
		WorldProvider real = Scenery.enter(world, -1);
		check(!FarClouds.areDrawn(client, 1.0F), "there should be no clouds in the Nether");
		Scenery.setProvider(world, real);

		int clouds = client.gameSettings.clouds;
		client.gameSettings.clouds = 2;
		for (int chunks : new int[] {0, 128}) {
			set(NewerOption.CLOUD_DISTANCE, chunks);
			double[] seen = new double[1];
			real.setCloudRenderer(new IRenderHandler() {
				@Override
				public void render(final float partialTicks, final WorldClient drawn, final Minecraft minecraft) {
					Matrix4f projection = ModelView.read(GL11.GL_PROJECTION_MATRIX);
					seen[0] = projection.m32 / (projection.m22 + 1.0);
				}
			});
			check(!FarClouds.areDrawn(client, 1.0F), "another mod's clouds should stay");
			Internals.set(client.entityRenderer, EntityRenderer.class, "farPlaneDistance", 64.0F);
			Fog.drawClouds(client);
			real.setCloudRenderer(null);
			double expected = chunks == 0 ? 256.0 : 2048.0;
			LOGGER.info("The camera sees {} blocks far with clouds within {} chunks", seen[0], chunks);
			check(Math.abs(seen[0] - expected) < expected * 0.01, "the camera should see clouds " + expected + " blocks away, but sees " + seen[0]);
		}
		client.gameSettings.clouds = clouds;
		set(NewerOption.CLOUD_DISTANCE, 0);
	}

	/** Clouds move all the time, so now and then there is hardly one above, or nothing else. */
	private static void moveClouds(final Minecraft client, final int[] sky) {
		client.gameSettings.clouds = 2;
		set(NewerOption.CLOUD_DISTANCE, 0);
		for (int ticks = 0; ticks < 20_000; ticks += 500) {
			Internals.set(client.renderGlobal, RenderGlobal.class, "cloudTickCounter", ticks);
			int[] clouds = WorldPicture.draw(client, 0.0F, -90.0F);
			int pixels = 0;
			int cloudy = 0;
			for (int y = client.displayHeight / 4; y < client.displayHeight * 3 / 4; y++) {
				for (int x = client.displayWidth / 4; x < client.displayWidth * 3 / 4; x++) {
					int red = (y * client.displayWidth + x) * WorldPicture.COLORS;
					pixels++;
					cloudy += clouds[red] - sky[red] > 10 ? 1 : 0;
				}
			}
			if (cloudy > pixels * 0.2 && cloudy < pixels * 0.8) {
				return;
			}
		}
		throw new AssertionError("there should be clouds above at some time");
	}

	/** Above the player, far clouds are the same as the usual ones. */
	private static void checkCloudPicture(final Minecraft client) {
		int usual = client.gameSettings.clouds;
		int chunks = client.gameSettings.renderDistanceChunks;
		client.gameSettings.renderDistanceChunks = 16;
		client.gameSettings.clouds = 0;
		int[] sky = WorldPicture.draw(client, 0.0F, -90.0F);
		moveClouds(client, sky);
		for (int style : new int[] {2, 1}) {
			client.gameSettings.clouds = style;
			set(NewerOption.CLOUD_DISTANCE, 0);
			int[] near = WorldPicture.draw(client, 0.0F, -90.0F);
			set(NewerOption.CLOUD_DISTANCE, 128);
			int[] far = WorldPicture.draw(client, 0.0F, -90.0F);
			int pixels = 0;
			int cloudy = 0;
			int same = 0;
			double nearLight = 0.0;
			double farLight = 0.0;
			// The middle, as the usual clouds end in the fog.
			for (int y = client.displayHeight / 4; y < client.displayHeight * 3 / 4; y++) {
				for (int x = client.displayWidth / 4; x < client.displayWidth * 3 / 4; x++) {
					int red = (y * client.displayWidth + x) * WorldPicture.COLORS;
					int nearRed = near[red] - sky[red];
					int farRed = far[red] - sky[red];
					pixels++;
					cloudy += nearRed > 10 ? 1 : 0;
					same += nearRed > 10 == farRed > 10 ? 1 : 0;
					nearLight += nearRed;
					farLight += farRed;
				}
			}
			String what = style == 2 ? "fancy" : "fast";
			double share = cloudy / (double) pixels;
			double strength = farLight / nearLight;
			LOGGER.info("{} of 1 of the sky above has {} clouds, {} of it is the same with far clouds, which are {} times as strong", share, what,
					same / (double) pixels, strength);
			check(share > 0.05 && share < 0.95, "there should be some " + what + " clouds above, but they cover " + share);
			check(same > pixels * 0.99, "far " + what + " clouds should be at the same places, but only " + same + " of " + pixels + " pixels agree");
			check(strength > 0.9 && strength < 1.0, "far " + what + " clouds should be a little weaker, but are " + strength + " times as strong");
		}
		client.gameSettings.clouds = usual;
		client.gameSettings.renderDistanceChunks = chunks;
		set(NewerOption.CLOUD_DISTANCE, 0);
	}

	private static void takePictureOfClouds(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			client.thePlayer.rotationPitch = -12.0F;
			set(NewerOption.CLOUD_DISTANCE, 128);
		});
		context.waitForFrames(3);
		context.tryTakeScreenshot("version-far-clouds");
		context.runOnClient(client -> {
			client.thePlayer.rotationPitch = 0.0F;
			set(NewerOption.CLOUD_DISTANCE, 0);
		});
	}

	// The simulation distance

	private static final int REACH = 10;
	private static final int[] AWAY = {5, 6, 7};
	private static final int SIMULATED_TICKS = 30;

	private static void checkSimulation(final ClientGameTestContext context) {
		context.runOnClient(client -> client.gameSettings.renderDistanceChunks = REACH);
		context.runCommand("setworldspawn 3000 4 0");
		for (int ticks = 0; !context.computeOnServer(server -> GameRuleValues.world(server).isAreaLoaded(BlockPos.ORIGIN, REACH * CHUNK - 1)); ticks++) {
			check(ticks < 600, "the chunks around the player should load");
			context.waitTick();
		}
		checkSimulation(context, "without a limit", 4, "EFB EFB EFB", 21 * 21, 15 * 15);
		checkSimulation(context, "with a limit of 5 chunks", 5, "EFB -FB ---", 13 * 13, 11 * 11);
		checkSimulation(context, "with a limit of 6 chunks", 6, "EFB EFB -FB", 15 * 15, 13 * 13);
		// What was put off is done once it is near enough.
		boolean wasUp = button(context, AWAY[2]);
		context.runOnClient(client -> set(NewerOption.SIMULATION_DISTANCE, 5));
		press(context, AWAY[2]);
		GameRuleValues.waitForServer(context, SIMULATED_TICKS);
		boolean isPressed = !button(context, AWAY[2]);
		context.runOnClient(client -> set(NewerOption.SIMULATION_DISTANCE, 4));
		GameRuleValues.waitForServer(context, SIMULATED_TICKS);
		check(wasUp && isPressed && button(context, AWAY[2]), "a button that is too far away should come up once it is near enough, was up: " + wasUp
				+ ", stayed pressed: " + isPressed + ", came up: " + button(context, AWAY[2]));
		// The world's spawn goes on without players, as in 1.8.9. Of the chunks around it, mobs appear in those around the player.
		context.runCommand("setworldspawn " + AWAY[2] * CHUNK + " 4 0");
		checkSimulation(context, "with a limit of 5 chunks near the spawn", 5, "EFB EFB EFB", 13 * 13, 11 * 11 + 9 * 15 - 7 * 11);
		context.runCommand("setworldspawn 0 4 0");
		context.runOnClient(client -> set(NewerOption.SIMULATION_DISTANCE, NewerOption.SIMULATION_DISTANCE.defaultValue()));
	}

	private static BlockPos place(final int chunksAway) {
		return new BlockPos(chunksAway * CHUNK + CHUNK / 2, Course.GROUND, CHUNK / 2);
	}

	private static void press(final ClientGameTestContext context, final int chunksAway) {
		context.runOnServer(server -> {
			World world = GameRuleValues.world(server);
			world.setBlockState(place(chunksAway), Blocks.stone_button.getDefaultState().withProperty(BlockButton.FACING, EnumFacing.UP)
					.withProperty(BlockButton.POWERED, true), 2);
			world.scheduleUpdate(place(chunksAway), Blocks.stone_button, 5);
		});
	}

	/** Whether the button has come up again. */
	private static boolean button(final ClientGameTestContext context, final int chunksAway) {
		return context.computeOnServer(server -> !GameRuleValues.world(server).getBlockState(place(chunksAway)).getValue(BlockButton.POWERED));
	}

	/**
	 * Lets the server run for a while.
	 *
	 * @param expected whether entities (E), furnaces (F), and buttons (B) go on in each of the chunks {@link #AWAY}
	 * @param chance in how many chunks something happens to blocks by chance
	 * @param spawning in how many chunks mobs can appear
	 */
	private static void checkSimulation(final ClientGameTestContext context, final String when, final int option, final String expected, final int chance,
			final int spawning) {
		context.runOnClient(client -> set(NewerOption.SIMULATION_DISTANCE, option));
		GameRuleValues.waitForServer(context, 2);
		EntityPig[] pigs = new EntityPig[AWAY.length];
		TileEntityFurnace[] furnaces = new TileEntityFurnace[AWAY.length];
		context.runOnServer(server -> {
			WorldServer world = GameRuleValues.world(server);
			for (int i = 0; i < AWAY.length; i++) {
				pigs[i] = new EntityPig(world);
				pigs[i].setPosition(place(AWAY[i]).getX() + 0.5, Course.GROUND, place(AWAY[i]).getZ() - 3.5);
				world.spawnEntityInWorld(pigs[i]);
				BlockPos pos = place(AWAY[i]).north(6);
				world.setBlockState(pos, Blocks.lit_furnace.getDefaultState(), 2);
				furnaces[i] = (TileEntityFurnace) world.getTileEntity(pos);
				furnaces[i].setField(0, 1000);
			}
		});
		for (int away : AWAY) {
			press(context, away);
		}
		int[] before = context.computeOnServer(server -> {
			int[] ages = new int[AWAY.length];
			for (int i = 0; i < AWAY.length; i++) {
				ages[i] = pigs[i].ticksExisted;
			}
			return ages;
		});
		GameRuleValues.waitForServer(context, SIMULATED_TICKS);
		StringBuilder found = new StringBuilder();
		for (int i = 0; i < AWAY.length; i++) {
			int index = i;
			int age = context.computeOnServer(server -> pigs[index].ticksExisted) - before[i];
			int burned = 1000 - context.computeOnServer(server -> furnaces[index].getField(0));
			LOGGER.info("{}, {} chunks away, a pig lived for {} ticks and a furnace burned for {}", when, AWAY[i], age, burned);
			found.append(i == 0 ? "" : " ").append(age >= SIMULATED_TICKS - 2 ? "E" : age == 0 ? "-" : "?")
					.append(burned >= SIMULATED_TICKS - 2 ? "F" : burned <= 0 ? "-" : "?").append(button(context, AWAY[i]) ? "B" : "-");
		}
		check(found.toString().equals(expected), "what goes on " + when + " should be " + expected + ", was " + found);
		int chosen = context.computeOnServer(server -> ((Set<?>) Internals.get(GameRuleValues.world(server), World.class, "activeChunkSet")).size());
		int spawned = context.computeOnServer(VersionWorldOptionsGameTest::countSpawning);
		LOGGER.info("{}, something happens by chance in {} chunks, and mobs appear in {}", when, chosen, spawned);
		check(chosen == chance, "something should happen by chance in " + chance + " chunks " + when + ", but does in " + chosen);
		check(spawned == spawning, "mobs should appear in " + spawning + " chunks " + when + ", but do in " + spawned);
		context.runOnServer(server -> {
			for (int i = 0; i < AWAY.length; i++) {
				pigs[i].setDead();
				furnaces[i].getWorld().setBlockToAir(furnaces[i].getPos());
			}
		});
	}

	private static int countSpawning(final MinecraftServer server) {
		SpawnerAnimals spawner = new SpawnerAnimals();
		spawner.findChunksForSpawning(GameRuleValues.world(server), false, true, false);
		return ((Set<?>) Internals.get(spawner, SpawnerAnimals.class, "eligibleChunksForSpawning")).size();
	}

	// New chunks

	private static final int FADE = 40;
	private static final long FADE_MILLIS = 2000L;

	private static void checkFade(final ClientGameTestContext context, final Course course) {
		context.runOnClient(client -> client.gameSettings.renderDistanceChunks = 8);
		course.hover(0.5, Course.GROUND + 3.0, 0.5, 0.0F);
		context.runOnClient(client -> {
			client.thePlayer.rotationYaw = client.thePlayer.prevRotationYaw = 0.0F;
			client.thePlayer.rotationPitch = client.thePlayer.prevRotationPitch = 6.0F;
		});
		context.waitFor("the chunks in front of the player", VersionWorldOptionsGameTest::isSurroundingsLoaded);
		context.waitTicks(20);
		context.waitFor("the sections in front of the player", VersionWorldOptionsGameTest::isEverythingBuilt);
		context.runOnClient(client -> set(NewerOption.CHUNK_FADE, FADE));
		context.runOnClient(VersionWorldOptionsGameTest::checkFadePicture);
		context.runOnClient(VersionWorldOptionsGameTest::checkHiddenEntities);
		context.runOnClient(client -> client.renderGlobal.loadRenderers());
		long start = Minecraft.getSystemTime();
		context.waitForFrames(3);
		context.tryTakeScreenshot("version-chunk-fade");
		context.waitFor("new sections", client -> sections(client).stream().anyMatch(section -> since(section) >= start));
		context.runOnClient(client -> {
			for (RenderChunk section : sections(client)) {
				boolean isNew = since(section) == 0L;
				check(isNew || since(section) >= start && since(section) <= Minecraft.getSystemTime(), "a section should appear when it is there, not at "
						+ since(section));
			}
			RenderChunk section = sections(client).stream().filter(each -> since(each) != 0L).findFirst().get();
			BlockPos pos = section.getPosition();
			section.setPosition(pos.add(1024, 0, 0));
			check(since(section) == 0L, "a section that is somewhere else should appear anew");
			section.setPosition(pos);
			set(NewerOption.CHUNK_FADE, 0);
			client.renderGlobal.loadRenderers();
		});
		course.drop();
	}

	private static boolean isSurroundingsLoaded(final Minecraft client) {
		for (int x = -7; x <= 7; x++) {
			for (int z = -1; z <= 7; z++) {
				if (!client.theWorld.getChunkFromChunkCoords(x, z).isLoaded()) {
					return false;
				}
			}
		}
		return true;
	}

	/** Through a section that is not there yet, one sees the sky. */
	private static boolean isEverythingBuilt(final Minecraft client) {
		return ((Set<?>) Internals.get(client.renderGlobal, RenderGlobal.class, "chunksToUpdate")).isEmpty() && sections(client).stream().allMatch(section -> {
			ChunkCompileTaskGenerator task = (ChunkCompileTaskGenerator) Internals.get(section, RenderChunk.class, "compileTask");
			return task == null || task.getStatus() == ChunkCompileTaskGenerator.Status.DONE;
		});
	}

	private static List<RenderChunk> sections(final Minecraft client) {
		ViewFrustum all = (ViewFrustum) Internals.get(client.renderGlobal, RenderGlobal.class, "viewFrustum");
		List<RenderChunk> sections = new ArrayList<>();
		for (RenderChunk section : all.renderChunks) {
			sections.add(section);
		}
		return sections;
	}

	private static long since(final RenderChunk section) {
		return (long) Internals.get(section, RenderChunk.class, "version$shownSince");
	}

	private static void appearAt(final Minecraft client, final long time) {
		for (RenderChunk section : sections(client)) {
			Internals.set(section, RenderChunk.class, "version$shownSince", time);
		}
	}

	private static void checkFadePicture(final Minecraft client) {
		int[] usual = usualPicture(client);
		// The game builds some of the world in each frame.
		for (int i = 0, change = Integer.MAX_VALUE; i < 50 && change > 1; i++) {
			int[] next = usualPicture(client);
			change = mostOff(usual, next);
			usual = next;
		}
		for (long age : new long[] {-60_000L, 600L, 1500L}) {
			usual = usualPicture(client);
			long since = Minecraft.getSystemTime() - age;
			appearAt(client, since);
			int[] fading = WorldPicture.draw(client, 0.0F, 6.0F);
			FloatBuffer fog = BufferUtils.createFloatBuffer(16);
			GL11.glGetFloat(GL11.GL_FOG_COLOR, fog);
			long now = (long) Internals.get(ClientProxy.chunkFade(), ChunkFade.class, "now");
			double shown = Math.max(0.0, Math.min((now - since) / (double) FADE_MILLIS, 1.0));
			checkFadePicture(client, usual, fading, fog, shown);
			int unit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
			OpenGlHelper.setActiveTexture(GL13.GL_TEXTURE2);
			boolean isMixing = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
			OpenGlHelper.setActiveTexture(unit);
			check(!isMixing, "the third texture should only be used for new sections");
		}
		int most = Integer.MAX_VALUE;
		// Something far away may still come between two pictures.
		for (int i = 0; i < 5 && most > 1; i++) {
			usual = usualPicture(client);
			set(NewerOption.CHUNK_FADE, 0);
			appearAt(client, 0L);
			most = Math.min(most, mostOff(usual, WorldPicture.draw(client, 0.0F, 6.0F)));
			set(NewerOption.CHUNK_FADE, FADE);
		}
		check(most <= 1, "without the option, new sections should look as always, but are off by up to " + most);
	}

	/** What one sees when all sections have been there for long. */
	private static int[] usualPicture(final Minecraft client) {
		appearAt(client, 1L);
		return WorldPicture.draw(client, 0.0F, 6.0F);
	}

	private static int mostOff(final int[] first, final int[] second) {
		int most = 0;
		for (int i = 0; i < first.length; i++) {
			most = Math.max(most, Math.abs(first[i] - second[i]));
		}
		return most;
	}

	/** Compares the ground in front of the player with what it should be, which depends on how far away its section is. */
	private static void checkFadePicture(final Minecraft client, final int[] usual, final int[] fading, final FloatBuffer fog, final double shown) {
		double eyes = client.thePlayer.posY + client.thePlayer.getEyeHeight() - Course.GROUND;
		// Someone who flies sees more than the option says.
		Matrix4f projection = ModelView.read(GL11.GL_PROJECTION_MATRIX);
		double tall = 1.0 / projection.m11;
		double wide = 1.0 / projection.m00;
		double sin = Math.sin(Math.toRadians(6.0));
		double cos = Math.cos(Math.toRadians(6.0));
		int[] pixels = new int[3];
		double[] worst = new double[3];
		String[] where = new String[3];
		for (int row = 0; row < client.displayHeight; row++) {
			double up = ((row + 0.5) * 2.0 / client.displayHeight - 1.0) * tall;
			double down = sin - up * cos;
			if (down <= 0.0) {
				break;
			}
			double steps = eyes / down;
			for (int column = 0; column < client.displayWidth; column += 3) {
				double x = client.thePlayer.posX - ((column + 0.5) * 2.0 / client.displayWidth - 1.0) * wide * steps;
				double z = client.thePlayer.posZ + (cos + up * sin) * steps;
				if (z > 100.0 || isNearEdge(x, z) || Math.abs(x) > 100.0) {
					continue;
				}
				double away = Math.hypot(away(x, client.thePlayer.posX), away(z, client.thePlayer.posZ));
				double part = MathHelper.clamp_double((away - CHUNK) / CHUNK, 0.0, 1.0);
				double seen = 1.0 - (1.0 - shown) * part;
				int kind = part == 0.0 ? 0 : part < 1.0 ? 1 : 2;
				pixels[kind]++;
				for (int color = 0; color < WorldPicture.COLORS; color++) {
					int index = (row * client.displayWidth + column) * WorldPicture.COLORS + color;
					double mixed = fog.get(color) * WHITE + (usual[index] - fog.get(color) * WHITE) * seen;
					double off = Math.abs(mixed - fading[index]);
					if (off > worst[kind]) {
						worst[kind] = off;
						where[kind] = String.format("color %d at %.1f, %.1f: %d instead of %.1f, usually %d", color, x, z, fading[index], mixed, usual[index]);
					}
				}
			}
		}
		LOGGER.info("When {} of the new sections is seen, near ground, that between 16 and 32 blocks, and the rest are off by {}, {}, and {} of 255 at most", shown,
				worst[0], worst[1], worst[2]);
		check(pixels[0] > 1000 && pixels[1] > 1000 && pixels[2] > 1000, "all distances should be seen, but there are only " + Arrays.toString(pixels));
		check(worst[0] == 0.0 && worst[1] < 3.0 && worst[2] < 3.0, "the ground is off by " + Arrays.toString(worst) + " of 255 when " + shown
				+ " of it is seen: " + Arrays.toString(where));
	}

	/** The camera is a bit in front of the eyes. */
	private static boolean isNearEdge(final double x, final double z) {
		double intoX = Math.floorMod((long) Math.floor(x * 10.0), 160L) / 10.0;
		double intoZ = Math.floorMod((long) Math.floor(z * 10.0), 160L) / 10.0;
		return Math.min(intoX, intoZ) < 0.7 || Math.max(intoX, intoZ) > 15.3;
	}

	/** How far the section around {@code place} begins from {@code player} along one axis. */
	private static double away(final double place, final double player) {
		double start = Math.floor(place / CHUNK) * CHUNK;
		return Math.max(0.0, Math.max(start - player, player - start - CHUNK));
	}

	private static void checkHiddenEntities(final Minecraft client) {
		EntityPig pig = new EntityPig(client.theWorld);
		pig.setPosition(0.5, Course.GROUND, 40.5);
		ICamera everything = new ICamera() {
			@Override
			public boolean isBoundingBoxInFrustum(final AxisAlignedBB box) {
				return true;
			}

			@Override
			public void setPosition(final double x, final double y, final double z) {
			}
		};
		Set<String> drawn = new HashSet<>();
		Consumer<Boolean> chest = isSeenFromAfar -> {
			TileEntityRendererDispatcher blocks = TileEntityRendererDispatcher.instance;
			TileEntity block = new SeenBlock();
			block.setWorldObj(client.theWorld);
			block.setPos(new BlockPos(0, Course.GROUND, 40));
			blocks.mapSpecialRenderers.put(SeenBlock.class, new TileEntitySpecialRenderer<SeenBlock>() {
				@Override
				public void renderTileEntityAt(final SeenBlock entity, final double x, final double y, final double z, final float partialTicks,
						final int damage) {
					drawn.add(isSeenFromAfar ? "beacon" : "chest");
				}

				@Override
				public boolean forceTileEntityRender() {
					return isSeenFromAfar;
				}
			});
			blocks.entityX = client.thePlayer.posX;
			blocks.entityY = client.thePlayer.posY;
			blocks.entityZ = client.thePlayer.posZ;
			blocks.renderTileEntity(block, 1.0F, -1);
			blocks.mapSpecialRenderers.remove(SeenBlock.class);
		};
		// Of two seconds.
		for (long age : new long[] {0L, 400L, 800L, 5000L}) {
			appearAt(client, Minecraft.getSystemTime() - age);
			drawn.clear();
			if (client.getRenderManager().shouldRender(pig, everything, 0.0, 0.0, 0.0)) {
				drawn.add("pig");
			}
			chest.accept(false);
			chest.accept(true);
			LOGGER.info("{} milliseconds after the section appears, {} are drawn", age, drawn);
			int expected = age < 600L ? 1 : 3;
			check(drawn.contains("beacon") && drawn.size() == expected, "only a beacon should be drawn in sections of which less than 30 % is seen, but "
					+ age + " milliseconds after they appear, " + drawn + " are");
		}
	}

	/** Something that only a renderer of this test draws. */
	private static final class SeenBlock extends TileEntity {
		@Override
		public double getMaxRenderDistanceSquared() {
			return Double.MAX_VALUE;
		}
	}
}
