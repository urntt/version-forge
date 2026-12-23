package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.DrawnVertices.Vertex;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Consumer;
import net.minecraft.block.BlockEndPortalFrame;
import net.minecraft.block.BlockStainedGlass;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.tileentity.MobSpawnerBaseLogic;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.tileentity.TileEntityEndPortal;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import org.lwjgl.util.vector.Matrix4f;

/**
 * Compares how spawners, beacons, and end portals are drawn with the newer game. {@code version-gametest/beacon_beam.txt}
 * and the matrices of the mobs come from its own code, run without a window.
 */
final class VersionBlockEntitiesGameTest implements ClientGameTest {
	private static final int GROUND = Course.GROUND;
	private static final BlockPos BEACON = new BlockPos(4, GROUND, 6);
	private static final BlockPos PORTAL = new BlockPos(0, GROUND, 4);
	private static final String BEAMS = "/version-gametest/beacon_beam.txt";
	private static final String PLACES = "%.3f %.0f %.3f %d %.0f %.2f";
	private static final Field ROTATION = GameRuleValues.field(MobSpawnerBaseLogic.class, "mobRotation");
	private static final Field PREVIOUS_ROTATION = GameRuleValues.field(MobSpawnerBaseLogic.class, "prevMobRotation");
	private static final double PRECISION = 5.0E-4;
	private static final int LONG_TIME = 40_000_000;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		checkMobs(context);
		checkBeam(context, course);
		checkPortal(context, course);
		context.leaveWorld();
	}

	/** {@code spin} is in degrees; the spawner counts in steps of ten. */
	private static void checkMobs(final ClientGameTestContext context) {
		// Rows of the matrix from the newer game: 0.2724359 is 0.53125 over the zombie's height.
		checkMob(context, GameVersion.V26_4_1, "Zombie", 100.0, new double[] {-4.731E-2, -1.341E-1, 2.324E-1, 5.000E-1, 0.0, 2.359E-1,
				1.362E-1, 2.000E-1, -2.683E-1, 2.365E-2, -4.097E-2, 5.000E-1});
		checkMob(context, GameVersion.V26_4_1, "Pig", 250.0, new double[] {-1.817E-1, 2.496E-1, -4.323E-1, 5.000E-1, 0.0, 4.601E-1, 2.656E-1,
				2.000E-1, 4.992E-1, 9.085E-2, -1.574E-1, 5.000E-1});
		// Without a turn: 0.4 back along the tilted axis from the point 0.4 above the bottom.
		double cos = Math.cos(Math.toRadians(30.0));
		checkMob(context, GameVersion.V1_8_9, "Zombie", 0.0, new double[] {0.4375, 0.0, 0.0, 0.5, 0.0, 0.4375 * cos, 0.4375 * 0.5,
				0.4 - 0.4 * cos, 0.0, -0.4375 * 0.5, 0.4375 * cos, 0.5 + 0.4 * 0.5});
	}

	private static void checkMob(final ClientGameTestContext context, final GameVersion version, final String mob, final double spin,
			final double[] expected) {
		Settings.choose(context, Features.SPAWNER_MOB, version);
		double[] placed = context.computeOnClient(client -> {
			TileEntityMobSpawner spawner = at(client, new TileEntityMobSpawner(), BEACON);
			spawner.getSpawnerBaseLogic().setEntityName(mob);
			turn(spawner.getSpawnerBaseLogic(), spin / 10.0 - 1.0, spin / 10.0 + 1.0);
			Matrix4f matrix = DrawnMob.of(() -> draw(spawner, 0.0, 0.0, 0.0, 0.5F));
			check(matrix != null, "a spawner should draw its mob");
			return new double[] {matrix.m00, matrix.m10, matrix.m20, matrix.m30, matrix.m01, matrix.m11, matrix.m21, matrix.m31, matrix.m02,
					matrix.m12, matrix.m22, matrix.m32};
		});
		Settings.choose(context, Features.SPAWNER_MOB, GameVersion.VANILLA);
		double difference = 0.0;
		for (int i = 0; i < expected.length; i++) {
			difference = Math.max(difference, Math.abs(expected[i] - placed[i]));
		}
		LOGGER.info("In {}, a spawner draws a {} with the matrix {}, {} from what is expected", version.id(), mob, Arrays.toString(placed),
				difference);
		check(difference < PRECISION, "in " + version.id() + ", a spawner should draw a " + mob + " with the matrix "
				+ Arrays.toString(expected) + ", but it was " + Arrays.toString(placed));
	}

	private static void turn(final MobSpawnerBaseLogic spawner, final double previous, final double current) {
		try {
			PREVIOUS_ROTATION.setDouble(spawner, previous);
			ROTATION.setDouble(spawner, current);
		} catch (IllegalAccessException e) {
			throw new AssertionError(e);
		}
	}

	private static void checkBeam(final ClientGameTestContext context, final Course course) {
		Map<String, List<Vertex>> beams = beams();
		List<Vertex> twoSegments = new ArrayList<>(beams.get("width 1.0 time 0.25 from 0 height 3"));
		twoSegments.addAll(beams.get("width 1.0 time 0.25 from 3 height 2048"));
		Map<BlockPos, IBlockState> blocks = new LinkedHashMap<>();
		for (BlockPos pos : BlockPos.getAllInBox(BEACON.add(-1, -1, -1), BEACON.add(1, -1, 1))) {
			blocks.put(pos, Blocks.iron_block.getDefaultState());
		}
		blocks.put(BEACON, Blocks.beacon.getDefaultState());
		BlockPos glass = BEACON.up(3);
		blocks.put(glass, Blocks.stained_glass.getDefaultState().withProperty(BlockStainedGlass.COLOR, EnumDyeColor.LIGHT_BLUE));
		course.place(blocks);
		// 40 million ticks into the world, whose beam is drawn as at its start.
		checkBeam(context, "of two segments", 0.0, 0.0, LONG_TIME, 0.25F, twoSegments);
		course.place(glass, Blocks.air.getDefaultState());
		// The middle of the beacon is 240 blocks from the camera.
		checkBeam(context, "from afar", 143.5, -192.5, 37, 0.5F, beams.get("width 2.5 time 37.5 from 0 height 2048"));

		double older = glowWidth(context, GameVersion.V1_8_9);
		double newer = glowWidth(context, GameVersion.V26_4_1);
		LOGGER.info("The glow of a beam is {} blocks wide in 1.8.9 and {} in 26.4.1", older, newer);
		check(Math.abs(older - 0.6) < PRECISION && Math.abs(newer - 0.5) < PRECISION, "the glow of a beam should be 0.6 blocks wide in "
				+ "1.8.9 and 0.5 in 26.4.1, but was " + older + " and " + newer);
		course.stand(BEACON.getX() - 3.5, GROUND, BEACON.getZ() - 5.5, -30.0F);
		context.runOnClient(client -> client.thePlayer.rotationPitch = -20.0F);
		screenshots(context, "beam", version -> Settings.choose(context, Features.BEACON_BEAM, version));
		course.clear(BEACON.add(-1, 0, -1), BEACON.add(1, 4, 1));
	}

	private static void checkBeam(final ClientGameTestContext context, final String description, final double x, final double z,
			final long time, final float partialTicks, final List<Vertex> expected) {
		Settings.choose(context, Features.BEACON_BEAM, GameVersion.V26_4_1);
		List<Vertex> drawn = context.computeOnClient(client -> drawBeam(client, x, z, time, partialTicks));
		Settings.choose(context, Features.BEACON_BEAM, GameVersion.VANILLA);
		// From the beacon, as the newer game's.
		List<Vertex> placed = new ArrayList<>();
		for (Vertex vertex : drawn) {
			placed.add(new Vertex((float) (vertex.x - x), vertex.y, (float) (vertex.z - z), vertex.alpha, vertex.u, vertex.v));
		}
		TreeSet<String> missing = new TreeSet<>(DrawnVertices.quads(expected, PLACES));
		TreeSet<String> extra = new TreeSet<>(DrawnVertices.quads(placed, PLACES));
		int count = extra.size();
		TreeSet<String> both = new TreeSet<>(missing);
		both.retainAll(extra);
		missing.removeAll(both);
		extra.removeAll(both);
		LOGGER.info("A beam {} in 26.4.1 has {} sides, of which {} differ from the newer game's", description, count, extra.size());
		check(missing.isEmpty() && extra.isEmpty() && drawn.size() == expected.size(), "a beam " + description + " in 26.4.1 should have the sides "
				+ missing + ", but had " + extra);
	}

	private static List<Vertex> drawBeam(final Minecraft client, final double x, final double z, final long time, final float partialTicks) {
		long before = client.theWorld.getTotalWorldTime();
		TileEntityBeacon beacon = (TileEntityBeacon) client.theWorld.getTileEntity(BEACON);
		beacon.updateBeacon();
		client.theWorld.getWorldInfo().setWorldTotalTime(time);
		try {
			return DrawnVertices.of(() -> draw(beacon, x, 0.0, z, partialTicks));
		} finally {
			client.theWorld.getWorldInfo().setWorldTotalTime(before);
		}
	}

	private static double glowWidth(final ClientGameTestContext context, final GameVersion version) {
		Settings.choose(context, Features.BEACON_BEAM, version);
		double width = context.computeOnClient(client -> {
			float low = Float.MAX_VALUE;
			float high = -Float.MAX_VALUE;
			for (Vertex vertex : drawBeam(client, 0.0, 0.0, 0L, 0.0F)) {
				if (vertex.alpha < 255) {
					low = Math.min(low, vertex.x);
					high = Math.max(high, vertex.x);
				}
			}
			return (double) (high - low);
		});
		Settings.choose(context, Features.BEACON_BEAM, GameVersion.VANILLA);
		return width;
	}

	/** The newer game's beams, by the values they were drawn with. */
	private static Map<String, List<Vertex>> beams() {
		Map<String, List<Vertex>> beams = new LinkedHashMap<>();
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(VersionBlockEntitiesGameTest.class.getResourceAsStream(BEAMS),
				StandardCharsets.UTF_8))) {
			List<Vertex> beam = null;
			for (String line = reader.readLine(); line != null; line = reader.readLine()) {
				if (line.startsWith("width")) {
					beam = new ArrayList<>();
					beams.put(line, beam);
				} else {
					String[] values = line.split(" ");
					beam.add(new Vertex(Float.parseFloat(values[0]), Float.parseFloat(values[1]), Float.parseFloat(values[2]),
							Integer.parseInt(values[3]), Float.parseFloat(values[4]), Float.parseFloat(values[5])));
				}
			}
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		return beams;
	}

	private static void checkPortal(final ClientGameTestContext context, final Course course) {
		check(context.computeOnClient(client -> OpenGlHelper.isFramebufferEnabled()), "this test needs framebuffers");
		Settings.choose(context, Features.END_PORTAL, GameVersion.V26_4_1);
		checkSurface(context, true, 0L, 0.0F);
		checkSurface(context, true, LONG_TIME + 17_291L, 0.5F);
		checkSurface(context, false, 5_003L, 0.25F);
		int[] fog = context.computeOnClient(client -> new PortalPixels(client).inFog(at(client, new TileEntityEndPortal(), PORTAL), 0.4F, 0.2F,
				0.6F));
		check(Arrays.equals(fog, new int[] {102, 51, 153}), "a portal deep in fog should have its color, but was " + Arrays.toString(fog));
		TreeSet<Double> newer = heights(context);
		Settings.choose(context, Features.END_PORTAL, GameVersion.VANILLA);
		TreeSet<Double> older = heights(context);
		LOGGER.info("An end portal is drawn {} blocks up in 1.8.9 and {} in 26.4.1", older, newer);
		check(older.equals(new TreeSet<>(Arrays.asList(0.75))) && newer.equals(new TreeSet<>(Arrays.asList(0.375, 0.75))),
				"an end portal should be drawn 0.75 blocks up in 1.8.9, and 0.375 and 0.75 in 26.4.1, but was " + older + " and " + newer);

		Map<BlockPos, IBlockState> blocks = new LinkedHashMap<>();
		for (int i = -1; i <= 1; i++) {
			for (EnumFacing side : EnumFacing.HORIZONTALS) {
				blocks.put(PORTAL.offset(side, 2).offset(side.rotateY(), i), Blocks.end_portal_frame.getDefaultState()
						.withProperty(BlockEndPortalFrame.FACING, side.getOpposite()).withProperty(BlockEndPortalFrame.EYE, true));
			}
		}
		BlockPos.getAllInBox(PORTAL.add(-1, 0, -1), PORTAL.add(1, 0, 1)).forEach(pos -> blocks.put(pos, Blocks.end_portal.getDefaultState()));
		course.place(blocks);
		course.stand(PORTAL.getX() + 0.5, GROUND, PORTAL.getZ() - 2.5, 0.0F);
		context.runOnClient(client -> client.thePlayer.rotationPitch = 30.0F);
		screenshots(context, "portal", version -> Settings.choose(context, Features.END_PORTAL, version));
		course.clear(PORTAL.add(-2, 0, -2), PORTAL.add(2, 0, 2));
	}

	private static void checkSurface(final ClientGameTestContext context, final boolean isFromAbove, final long time, final float partialTicks) {
		double[] differences = context.computeOnClient(client -> {
			long before = client.theWorld.getTotalWorldTime();
			client.theWorld.getWorldInfo().setWorldTotalTime(time);
			try {
				return new PortalPixels(client).differences(at(client, new TileEntityEndPortal(), PORTAL), isFromAbove, partialTicks, 8);
			} finally {
				client.theWorld.getWorldInfo().setWorldTotalTime(before);
			}
		});
		String side = isFromAbove ? "above" : "below";
		LOGGER.info("From {} at the time {}, an end portal in 26.4.1 is {} of 255 from the newer game's on average, and {} of its pixels are more "
				+ "than 8", side, time, differences[0], differences[1]);
		check(differences[0] < 1.5 && differences[1] < 0.02, "from " + side + " at the time " + time + ", an end portal in 26.4.1 should look "
				+ "like the newer game's, but is " + differences[0] + " of 255 away on average, and more than 8 in " + differences[1]);
	}

	private static TreeSet<Double> heights(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			TreeSet<Double> heights = new TreeSet<>();
			TileEntityEndPortal portal = at(client, new TileEntityEndPortal(), PORTAL);
			for (Vertex vertex : DrawnVertices.of(() -> draw(portal, 0.0, 0.0, 0.0, 0.0F))) {
				heights.add((double) vertex.y);
			}
			return heights;
		});
	}

	private static void screenshots(final ClientGameTestContext context, final String name, final Consumer<GameVersion> choose) {
		for (GameVersion version : new GameVersion[] {GameVersion.V1_8_9, GameVersion.V26_4_1}) {
			choose.accept(version);
			context.waitForFrames(3);
			context.takeScreenshot("version-" + name + "-" + version.id());
		}
		choose.accept(GameVersion.VANILLA);
	}

	/** A block entity that is only drawn, not in the world. */
	private static <T extends TileEntity> T at(final Minecraft client, final T entity, final BlockPos pos) {
		entity.setWorldObj(client.theWorld);
		entity.setPos(pos);
		return entity;
	}

	private static void draw(final TileEntity entity, final double x, final double y, final double z, final float partialTicks) {
		TileEntityRendererDispatcher.instance.getSpecialRenderer(entity).renderTileEntityAt(entity, x, y, z, partialTicks, -1);
	}
}
