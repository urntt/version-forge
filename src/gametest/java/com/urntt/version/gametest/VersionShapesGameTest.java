package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.block.Aim;
import com.urntt.version.block.BlockShape;
import com.urntt.version.block.BlockShapes;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.ShapeSamples.Sample;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCake;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockFlower;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

/** Measures the shapes of blocks: what the player collides with, aims at, and sees drawn around a block. */
final class VersionShapesGameTest implements ClientGameTest {
	private static final int GROUND = 4;
	private static final BlockPos CORNER = new BlockPos(-22, GROUND + 6, -22);
	private static final int GRID = 32;
	private static final double SIXTEENTHS = 16.0;
	/** Away from the sides of the block that a line starts and ends at, so that it stays in it. */
	private static final double INSET = 1.0E-4;
	private static final double PRECISION = 1.0E-3;
	private static final int DROP_TICKS = 12;
	private static final int ARROW_TICKS = 30;
	private static final Feature[] SHAPES = {Features.LADDER_SHAPE, Features.LILY_PAD_SHAPE, Features.FARMLAND_SHAPE, Features.PANE_SHAPE,
			Features.END_PORTAL_FRAME_SHAPE, Features.BREWING_STAND_SHAPE, Features.CAULDRON_SHAPE, Features.HOPPER_SHAPE,
			Features.ANVIL_SHAPE, Features.CROP_OUTLINE, Features.FENCE_OUTLINE, Features.WIRE_OUTLINE, Features.SMALL_OUTLINE,
			Features.STAIR_OUTLINE};
	private static final BlockPos SPOT = new BlockPos(3, GROUND, 3);
	private static final double SPOT_X = SPOT.getX() + 0.5;
	private static final double SPOT_Z = SPOT.getZ() + 0.5;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		context.runCommand("gamerule randomTickSpeed 0");
		checkSamples(context, course);
		checkHeights(context, course);
		checkInside(context, course);
		checkArrow(context, course);
		checkAim(context, course);
		checkBucket(context, course);
		checkFlowers(context, course);
		choose(context, GameVersion.VANILLA);
		context.runCommand("gamerule randomTickSpeed 3");
		context.leaveWorld();
	}

	private static void choose(final ClientGameTestContext context, final GameVersion version) {
		Settings.configure(context, config -> {
			for (Feature feature : SHAPES) {
				config.setVersion(feature, version);
			}
		});
	}

	/** Every shape, against what 26.4.1 says about its own; and that 1.8.9's are vanilla's. */
	private static void checkSamples(final ClientGameTestContext context, final Course course) {
		Map<String, Sample> samples = ShapeSamples.read(CORNER);
		Map<BlockPos, IBlockState> blocks = new LinkedHashMap<>();
		for (Sample sample : samples.values()) {
			blocks.putAll(ShapeSamples.blocks(sample));
		}
		course.place(blocks);
		choose(context, GameVersion.V26_4_1);
		check(samples.size() > 90, "there should be many samples, but there were " + samples.size());
		List<String> onClient = context.computeOnClient(client -> compareNewer(client.theWorld, client.thePlayer, samples));
		List<String> onServer = context.computeOnServer(server -> compareNewer(GameRuleValues.world(server), GameRuleValues.player(server),
				samples));
		LOGGER.info("In 26.4.1, {} blocks differ from the newer game on the client, {} on the server: {}", onClient.size(), onServer.size(),
				onClient);
		check(onClient.isEmpty() && onServer.isEmpty(), "blocks should have the shapes of the newer game, but these differ: " + onClient
				+ ", on the server " + onServer);
		choose(context, GameVersion.V1_8_9);
		List<String> vanillaOnClient = context.computeOnClient(client -> compareVanilla(client.theWorld, client.thePlayer, samples));
		List<String> vanillaOnServer = context.computeOnServer(server -> compareVanilla(GameRuleValues.world(server),
				GameRuleValues.player(server), samples));
		LOGGER.info("In 1.8.9, {} blocks differ from vanilla on the client, {} on the server", vanillaOnClient.size(), vanillaOnServer.size());
		check(vanillaOnClient.isEmpty() && vanillaOnServer.isEmpty(), "1.8.9's blocks should have vanilla's shapes, but these differ: "
				+ vanillaOnClient + ", on the server " + vanillaOnServer);
		Map<BlockPos, IBlockState> air = new LinkedHashMap<>();
		blocks.keySet().forEach(pos -> air.put(pos, Blocks.air.getDefaultState()));
		course.place(air);
	}

	private static List<String> compareNewer(final World world, final EntityPlayer player, final Map<String, Sample> samples) {
		List<String> differences = new ArrayList<>();
		for (Sample sample : samples.values()) {
			boolean[][][] expected = cells(sample.boxes);
			if (sample.isSolid()) {
				boolean[][][] collision = cells(collisions(world, player, sample.pos));
				if (!Arrays.deepEquals(collision, expected)) {
					differences.add(sample.name + " collides as " + describe(collisions(world, player, sample.pos)));
				}
			}
			int aims = sample.isOnlyDrawn() ? 0 : differentLines(world, sample.pos, expected, true);
			if (aims > 0) {
				differences.add(sample.name + " aimed at along " + aims + " lines");
			}
			if (sample.isSolid() && differentLines(world, sample.pos, expected, false) > 0) {
				differences.add(sample.name + " hit");
			}
			BlockShape outline = BlockShapes.outline(world, sample.pos, sample.state);
			TreeSet<String> edges = outline == null ? new TreeSet<>() : describe(outline.edges(0.0));
			TreeSet<String> newer = new TreeSet<>();
			for (double[] edge : sample.edges) {
				newer.add(Arrays.toString(edge));
			}
			if (!edges.equals(newer)) {
				differences.add(sample.name + " drawn as " + edges + " instead of " + newer);
			}
		}
		return differences;
	}

	private static List<String> compareVanilla(final World world, final EntityPlayer player, final Map<String, Sample> samples) {
		List<String> differences = new ArrayList<>();
		for (Sample sample : samples.values()) {
			Block block = sample.state.getBlock();
			List<AxisAlignedBB> vanilla = new ArrayList<>();
			block.addCollisionBoxesToList(world, sample.pos, sample.state, new AxisAlignedBB(sample.pos, sample.pos.add(1, 1, 1)), vanilla,
					player);
			String boxes = describe(relative(vanilla, sample.pos));
			String measured = describe(collisions(world, player, sample.pos));
			if (!measured.equals(boxes)) {
				differences.add(sample.name + " collides as " + measured + " instead of " + boxes);
			}
			Vec3 start = new Vec3(sample.pos).addVector(0.3, 1.0 - INSET, 0.4);
			Vec3 end = new Vec3(sample.pos).addVector(0.6, INSET, 0.7);
			String aimed = describe(Aim.trace(world, start, end, false, false, false));
			String expected = describe(block.collisionRayTrace(world, sample.pos, start, end));
			if (!aimed.equals(expected)) {
				differences.add(sample.name + " aimed at " + aimed + " instead of " + expected);
			}
			if (BlockShapes.outline(world, sample.pos, sample.state) != null) {
				differences.add(sample.name + " has another outline");
			}
		}
		return differences;
	}

	private static String describe(final MovingObjectPosition hit) {
		return hit == null ? "nothing" : hit.sideHit + " " + hit.hitVec;
	}

	private static List<AxisAlignedBB> relative(final List<AxisAlignedBB> boxes, final BlockPos pos) {
		List<AxisAlignedBB> relative = new ArrayList<>();
		for (AxisAlignedBB box : boxes) {
			relative.add(box.offset(-pos.getX(), -pos.getY(), -pos.getZ()));
		}
		return relative;
	}

	private static double[][] collisions(final World world, final EntityPlayer player, final BlockPos pos) {
		return relative(world.getCollidingBoundingBoxes(player, new AxisAlignedBB(pos, pos.add(1, 1, 1))), pos).stream()
				.map(box -> new double[] {box.minX * SIXTEENTHS, box.minY * SIXTEENTHS, box.minZ * SIXTEENTHS, box.maxX * SIXTEENTHS,
						box.maxY * SIXTEENTHS, box.maxZ * SIXTEENTHS}).toArray(double[][]::new);
	}

	private static String describe(final double[][] boxes) {
		return Arrays.deepToString(boxes);
	}

	private static String describe(final List<AxisAlignedBB> boxes) {
		return describe(boxes.stream().map(box -> new double[] {box.minX * SIXTEENTHS, box.minY * SIXTEENTHS, box.minZ * SIXTEENTHS,
				box.maxX * SIXTEENTHS, box.maxY * SIXTEENTHS, box.maxZ * SIXTEENTHS}).toArray(double[][]::new));
	}

	private static TreeSet<String> describe(final Iterable<double[]> edges) {
		TreeSet<String> described = new TreeSet<>();
		for (double[] edge : edges) {
			double[] scaled = new double[edge.length];
			for (int i = 0; i < edge.length; i++) {
				scaled[i] = Math.round(edge[i] * SIXTEENTHS * 1000.0) / 1000.0;
			}
			described.add(Arrays.toString(scaled));
		}
		return described;
	}

	/** Which of the cells of half a sixteenth that a block is made of are in one of the boxes. */
	private static boolean[][][] cells(final double[][] boxes) {
		boolean[][][] cells = new boolean[GRID][GRID][GRID];
		for (double[] box : boxes) {
			for (int x = (int) Math.round(box[0] * 2.0); x < Math.min(GRID, Math.round(box[3] * 2.0)); x++) {
				for (int y = (int) Math.round(box[1] * 2.0); y < Math.min(GRID, Math.round(box[4] * 2.0)); y++) {
					for (int z = (int) Math.round(box[2] * 2.0); z < Math.min(GRID, Math.round(box[5] * 2.0)); z++) {
						cells[x][y][z] = true;
					}
				}
			}
		}
		return cells;
	}

	/** Traces lines through every column of cells, from all six sides, and counts those that do not end at the first full cell. */
	private static int differentLines(final World world, final BlockPos pos, final boolean[][][] cells, final boolean isAim) {
		int different = 0;
		for (EnumFacing from : EnumFacing.VALUES) {
			for (int a = 0; a < GRID; a++) {
				for (int b = 0; b < GRID; b++) {
					int depth = 0;
					while (depth < GRID && !isFull(cells, from, a, b, depth)) {
						depth++;
					}
					Vec3 start = point(pos, from, a, b, INSET);
					Vec3 end = point(pos, from, a, b, 1.0 - INSET);
					MovingObjectPosition hit = isAim ? Aim.trace(world, start, end, false, false, false) : world.rayTraceBlocks(start, end);
					double measured = hit == null ? 1.0 : hit.hitVec.distanceTo(point(pos, from, a, b, 0.0));
					if (Math.abs(measured - (double) depth / GRID) > PRECISION * 2.0) {
						different++;
					}
				}
			}
		}
		return different;
	}

	private static boolean isFull(final boolean[][][] cells, final EnumFacing from, final int a, final int b, final int depth) {
		int along = from.getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE ? depth : GRID - 1 - depth;
		switch (from.getAxis()) {
			case X:
				return cells[along][a][b];
			case Y:
				return cells[a][along][b];
			default:
				return cells[a][b][along];
		}
	}

	private static Vec3 point(final BlockPos pos, final EnumFacing from, final int a, final int b, final double depth) {
		double along = from.getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE ? depth : 1.0 - depth;
		double first = (a + 0.5) / GRID;
		double second = (b + 0.5) / GRID;
		switch (from.getAxis()) {
			case X:
				return new Vec3(pos).addVector(along, first, second);
			case Y:
				return new Vec3(pos).addVector(first, along, second);
			default:
				return new Vec3(pos).addVector(first, second, along);
		}
	}

	/** How high the player stands on each block, on both sides. */
	private static void checkHeights(final ClientGameTestContext context, final Course course) {
		checkHeight(context, course, Features.FARMLAND_SHAPE, Blocks.farmland.getDefaultState(), 16.0, 15.0);
		checkHeight(context, course, Features.LILY_PAD_SHAPE, Blocks.waterlily.getDefaultState(), 0.25, 1.5);
		checkHeight(context, course, Features.CAULDRON_SHAPE, Blocks.cauldron.getDefaultState(), 5.0, 4.0);
		checkHeight(context, course, Features.HOPPER_SHAPE, Blocks.hopper.getDefaultState(), 10.0, 11.0);
		double carpet = height(context, course, Features.CARPET_SHAPE, GameVersion.V1_7_10, Blocks.carpet.getDefaultState());
		double cake = height(context, course, Features.CARPET_SHAPE, GameVersion.V1_7_10, Blocks.cake.getDefaultState());
		double newCarpet = height(context, course, Features.CARPET_SHAPE, GameVersion.V1_8_9, Blocks.carpet.getDefaultState());
		double newCake = height(context, course, Features.CARPET_SHAPE, GameVersion.V1_8_9, Blocks.cake.getDefaultState());
		LOGGER.info("The player stands {} and {} sixteenths high on a carpet and a cake in 1.7.10, {} and {} in 1.8.9", carpet, cake, newCarpet,
				newCake);
		check(isNear(carpet, 0.0) && isNear(cake, 7.0) && isNear(newCarpet, 1.0) && isNear(newCake, 8.0),
				"the player should stand 0 and 7 sixteenths high on a carpet and a cake in 1.7.10, 1 and 8 in 1.8.9, was " + carpet + " " + cake
						+ ", " + newCarpet + " " + newCake);
		checkEatenCake(context, course);
		course.place(SPOT, Blocks.air.getDefaultState());
	}

	private static void checkHeight(final ClientGameTestContext context, final Course course, final Feature feature, final IBlockState state,
			final double older, final double newer) {
		double inOlder = height(context, course, feature, GameVersion.V1_8_9, state);
		double inNewer = height(context, course, feature, GameVersion.V26_4_1, state);
		LOGGER.info("The player stands {} sixteenths high on {} in 1.8.9, {} in 26.4.1", inOlder, feature.id(), inNewer);
		check(isNear(inOlder, older) && isNear(inNewer, newer), "the player should stand " + older + " sixteenths high for " + feature.id()
				+ " in 1.8.9, " + newer + " in 26.4.1, was " + inOlder + ", " + inNewer);
	}

	private static boolean isNear(final double measured, final double expected) {
		return Math.abs(measured - expected) < PRECISION;
	}

	private static double height(final ClientGameTestContext context, final Course course, final Feature feature, final GameVersion version,
			final IBlockState state) {
		Settings.choose(context, feature, version);
		course.place(SPOT, Blocks.air.getDefaultState());
		course.place(SPOT, state);
		// Low enough not to trample farmland.
		course.put(SPOT_X, SPOT.getY() + 1.1, SPOT_Z, 0.0F);
		context.waitTicks(DROP_TICKS);
		course.checkServerAgrees("on " + feature.id() + " in " + version.id());
		return (course.position().yCoord - SPOT.getY()) * SIXTEENTHS;
	}

	/** What is left of an eaten cake keeps the lower height. */
	private static void checkEatenCake(final ClientGameTestContext context, final Course course) {
		course.place(SPOT, Blocks.cake.getDefaultState().withProperty(BlockCake.BITES, 2));
		Settings.choose(context, Features.CARPET_SHAPE, GameVersion.V1_7_10);
		String older = context.computeOnClient(client -> describe(collisions(client.theWorld, client.thePlayer, SPOT)));
		Settings.choose(context, Features.CARPET_SHAPE, GameVersion.V1_8_9);
		String vanilla = context.computeOnClient(client -> describe(collisions(client.theWorld, client.thePlayer, SPOT)));
		LOGGER.info("A cake with two bites taken collides as {} in 1.7.10 and {} in 1.8.9", older, vanilla);
		check(older.equals("[[5.0, 0.0, 1.0, 15.0, 7.0, 15.0]]") && vanilla.equals("[[5.0, 0.0, 1.0, 15.0, 8.0, 15.0]]"),
				"a cake with two bites taken should be 7 sixteenths high in 1.7.10 and 8 in 1.8.9, was " + older + ", " + vanilla);
	}

	/** Looking down at the wall inside a cauldron or a hopper counts as looking at its opening, as it did when it was a whole block. */
	private static void checkInside(final ClientGameTestContext context, final Course course) {
		choose(context, GameVersion.V26_4_1);
		for (IBlockState state : new IBlockState[] {Blocks.cauldron.getDefaultState(), Blocks.hopper.getDefaultState()}) {
			course.place(SPOT, Blocks.air.getDefaultState());
			course.place(SPOT, state);
			String side = context.computeOnClient(client -> {
				MovingObjectPosition hit = Aim.trace(client.theWorld, new Vec3(SPOT).addVector(0.3, 1.5, 0.5), new Vec3(SPOT).addVector(1.0, 0.7, 0.5),
						false, false, false);
				return hit.sideHit + String.format(Locale.ROOT, " %.4f", hit.hitVec.xCoord - SPOT.getX());
			});
			LOGGER.info("In 26.4.1, looking down at the inner wall of {} meets {}", state.getBlock().getUnlocalizedName(), side);
			check(side.equals("up 0.8750"), "looking down at the inner wall of a " + state.getBlock().getUnlocalizedName()
					+ " should meet its top at the wall, was " + side);
		}
		course.place(SPOT, Blocks.air.getDefaultState());
	}

	/** An arrow falls into the bowl of a newer hopper, and stays in it. */
	private static void checkArrow(final ClientGameTestContext context, final Course course) {
		course.stand(-3.5, GROUND, -3.5, 0.0F);
		course.place(SPOT, Blocks.hopper.getDefaultState());
		choose(context, GameVersion.V1_8_9);
		double older = arrowHeight(context);
		choose(context, GameVersion.V26_4_1);
		double newer = arrowHeight(context);
		LOGGER.info("An arrow shot down at a hopper stays {} sixteenths high in 1.8.9, {} in 26.4.1", older, newer);
		check(Math.abs(older - 16.0) < 1.0 && Math.abs(newer - 11.0) < 1.0,
				"an arrow should stay on a hopper 16 sixteenths high in 1.8.9, and in it 11 high in 26.4.1, was " + older + ", " + newer);
		course.place(SPOT, Blocks.air.getDefaultState());
	}

	private static double arrowHeight(final ClientGameTestContext context) {
		Entity arrow = context.computeOnServer(server -> {
			World world = GameRuleValues.world(server);
			EntityArrow shot = new EntityArrow(world, SPOT_X, GROUND + 4.0, SPOT_Z);
			shot.setThrowableHeading(0.0, -1.0, 0.0, 1.0F, 0.0F);
			world.spawnEntityInWorld(shot);
			return shot;
		});
		context.waitTicks(ARROW_TICKS);
		return context.computeOnServer(server -> {
			double height = (arrow.posY - GROUND) * SIXTEENTHS;
			arrow.setDead();
			return height;
		});
	}

	/** What the crosshair is on, what is drawn around it, where particles come from, and what an item on the server looks for. */
	private static void checkAim(final ClientGameTestContext context, final Course course) {
		IBlockState wheat = Blocks.wheat.getDefaultState().withProperty(BlockCrops.AGE, 7);
		course.place(SPOT.down(), Blocks.farmland.getDefaultState());
		course.place(SPOT, wheat);
		// The line from the eyes passes the wheat 10 sixteenths up.
		course.stand(SPOT_X, GROUND, SPOT_Z - 2.0, 0.0F);
		String older = aim(context, GameVersion.V1_8_9);
		String newer = aim(context, GameVersion.V26_4_1);
		LOGGER.info("Looking 10 sixteenths up fully grown wheat, 1.8.9: {}; 26.4.1: {}", older, newer);
		String expectedOlder = "crosshair on it: false, drawn: a box, particles 5.6 up, server on it: false, "
				+ "boat on it: false, sight blocked: false";
		String expectedNewer = "crosshair on it: true, drawn: a shape 16.0 high, particles 17.6 up, server on it: true, "
				+ "boat on it: true, sight blocked: false";
		check(older.equals(expectedOlder), "looking up wheat in 1.8.9 should give " + expectedOlder + ", was " + older);
		check(newer.equals(expectedNewer), "looking up wheat in 26.4.1 should give " + expectedNewer + ", was " + newer);
		context.takeScreenshot("version-outline-wheat");
		course.place(SPOT, Blocks.cauldron.getDefaultState());
		context.waitForFrames(3);
		context.takeScreenshot("version-outline-cauldron");
		course.clear(SPOT, SPOT);
	}

	private static String aim(final ClientGameTestContext context, final GameVersion version) {
		choose(context, version);
		float pitch = (float) Math.toDegrees(Math.atan2(1.62 - 0.625, 2.0));
		context.runOnClient(client -> {
			client.thePlayer.rotationPitch = pitch;
			client.thePlayer.prevRotationPitch = pitch;
		});
		context.waitTicks(3);
		DrawnOutline.forget();
		context.waitForFrames(3);
		boolean isOn = context.computeOnClient(client -> SPOT.equals(client.objectMouseOver.getBlockPos()));
		String drawn = DrawnOutline.describe();
		double particles = context.computeOnClient(VersionShapesGameTest::particleHeight);
		boolean isOnServer = context.computeOnServer(server -> SPOT.equals(itemTarget(GameRuleValues.world(server), GameRuleValues.player(server))));
		boolean isBoatOn = context.computeOnServer(server -> placesBoat(GameRuleValues.world(server), GameRuleValues.player(server)));
		boolean isSightBlocked = context.computeOnServer(server -> GameRuleValues.world(server).rayTraceBlocks(
				new Vec3(SPOT).addVector(0.5, 0.625, -0.5), new Vec3(SPOT).addVector(0.5, 0.625, 1.5)) != null);
		return String.format(Locale.ROOT, "crosshair on it: %s, drawn: %s, particles %.1f up, server on it: %s, boat on it: %s, sight blocked: %s",
				isOn, drawn, particles, isOnServer, isBoatOn, isSightBlocked);
	}

	/** Mines the top of the block for a tick, and tells how high the particle started. */
	/** How far up its block the particles of a block that is hit from above appear. */
	private static double particleHeight(final Minecraft client) {
		return particle(client, SPOT, EnumFacing.UP);
	}

	/** Where along the axis of {@code side} in its block the particles of a block that is hit there appear. */
	private static double particle(final Minecraft client, final BlockPos pos, final EnumFacing side) {
		try {
			Field layers = GameRuleValues.field(EffectRenderer.class, "fxLayers");
			client.effectRenderer.clearEffects(client.theWorld);
			client.effectRenderer.addBlockHitEffects(pos, side);
			for (List<EntityFX>[] layer : (List<EntityFX>[][]) layers.get(client.effectRenderer)) {
				for (List<EntityFX> particles : layer) {
					for (EntityFX particle : particles) {
						return coordinate(side, particle.posX - pos.getX(), particle.posY - pos.getY(), particle.posZ - pos.getZ()) * SIXTEENTHS;
					}
				}
			}
			return Double.NaN;
		} catch (IllegalAccessException e) {
			throw new AssertionError(e);
		}
	}

	/** Pours water while looking at grass from a height that a line goes through it to the ground right behind it. */
	private static void checkBucket(final ClientGameTestContext context, final Course course) {
		choose(context, GameVersion.VANILLA);
		course.place(SPOT, Blocks.tallgrass.getStateFromMeta(1));
		course.stand(SPOT_X, GROUND, SPOT_Z - 2.0, 0.0F);
		VersionDamageGameTest.compare(context, Features.BUCKET_AIM, "where a bucket pours water that is used on grass, on both sides",
				test -> test.computeOnServer(server -> poured(GameRuleValues.world(server), GameRuleValues.player(server))) + " "
						+ test.computeOnClient(client -> poured(client.theWorld, client.thePlayer)), "1 1", "-1 -1");
		course.place(SPOT, Blocks.air.getDefaultState());
	}

	/** How far behind the grass the water is, and takes it away again. */
	private static String poured(final World world, final EntityPlayer player) {
		float pitch = player.rotationPitch;
		player.rotationPitch = (float) Math.toDegrees(Math.atan2(player.getEyeHeight(), 2.9));
		player.prevRotationPitch = player.rotationPitch;
		Items.water_bucket.onItemRightClick(new ItemStack(Items.water_bucket), world, player);
		player.rotationPitch = pitch;
		player.prevRotationPitch = pitch;
		String found = "nowhere";
		for (int z = -2; z <= 3; z++) {
			BlockPos pos = SPOT.south(z);
			if (world.getBlockState(pos).getBlock() == Blocks.flowing_water) {
				found = Integer.toString(z);
				world.setBlockState(pos, Blocks.air.getDefaultState(), 2);
			}
		}
		return found;
	}

	/** Whether a boat that {@code player} uses is put on the wheat, and not on what is behind it. */
	private static boolean placesBoat(final World world, final EntityPlayer player) {
		Items.boat.onItemRightClick(new ItemStack(Items.boat), world, player);
		boolean isOn = false;
		for (EntityBoat boat : world.getEntitiesWithinAABB(EntityBoat.class, player.getEntityBoundingBox().expand(8.0, 8.0, 8.0))) {
			isOn = new BlockPos(boat).down().equals(SPOT);
			boat.setDead();
		}
		return isOn;
	}

	/** What an item that looks for its block itself, such as a bucket, finds. */
	private static BlockPos itemTarget(final World world, final EntityPlayer player) {
		try {
			Method find = Item.class.getDeclaredMethod("getMovingObjectPositionFromPlayer", World.class, EntityPlayer.class, boolean.class);
			find.setAccessible(true);
			MovingObjectPosition hit = (MovingObjectPosition) find.invoke(Items.bucket, world, player, true);
			return hit == null ? null : hit.getBlockPos();
		} catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
			throw new AssertionError(e);
		}
	}

	/** Flowers are aimed at where they are drawn. */
	private static void checkFlowers(final ClientGameTestContext context, final Course course) {
		IBlockState poppy = Blocks.red_flower.getDefaultState().withProperty(Blocks.red_flower.getTypeProperty(), BlockFlower.EnumFlowerType.POPPY);
		choose(context, GameVersion.V26_4_1);
		double greatest = 0.0;
		for (int x = 0; x < 4; x++) {
			BlockPos pos = SPOT.add(x, 0, 2 * x);
			course.place(pos, poppy);
			double[] distances = context.computeOnClient(client -> flowerDistances(client, pos, poppy));
			LOGGER.info("The outline of the poppy at {} is {} and {} sixteenths beside where it is drawn, which is {} beside the middle", pos,
					distances[0], distances[1], distances[2]);
			check(distances[0] < PRECISION && distances[1] < PRECISION, "a poppy's outline should be where it is drawn, but was "
					+ Arrays.toString(distances) + " sixteenths beside it");
			greatest = Math.max(greatest, distances[2]);
			checkParticles(context, pos, poppy);
			course.place(pos, Blocks.air.getDefaultState());
		}
		check(greatest > 1.0, "a poppy should be drawn beside the middle of its block, but was at most " + greatest + " sixteenths away");
	}

	/** The particles of each side appear a tenth of a block beside the outline. */
	private static void checkParticles(final ClientGameTestContext context, final BlockPos pos, final IBlockState state) {
		String expected = context.computeOnClient(client -> {
			AxisAlignedBB outline = BlockShapes.outline(client.theWorld, pos, state).bounds();
			return describeSides(side -> SIXTEENTHS * (side.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE
					? coordinate(side, outline.maxX, outline.maxY, outline.maxZ) + 0.1 : coordinate(side, outline.minX, outline.minY, outline.minZ) - 0.1));
		});
		String actual = context.computeOnClient(client -> describeSides(side -> particle(client, pos, side)));
		check(actual.equals(expected), "the particles of a poppy should appear at " + expected + " sixteenths, but were at " + actual);
	}

	private static String describeSides(final ToDoubleFunction<EnumFacing> places) {
		return Arrays.stream(EnumFacing.values()).map(side -> String.format(Locale.ROOT, "%s %.2f", side, places.applyAsDouble(side)))
				.collect(Collectors.joining(", "));
	}

	private static double coordinate(final EnumFacing side, final double x, final double y, final double z) {
		switch (side.getAxis()) {
			case X:
				return x;
			case Y:
				return y;
			default:
				return z;
		}
	}

	private static double[] flowerDistances(final Minecraft client, final BlockPos pos, final IBlockState state) {
		WorldRenderer buffer = new WorldRenderer(1 << 12);
		buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
		client.getBlockRendererDispatcher().renderBlock(state, pos, client.theWorld, buffer);
		buffer.finishDrawing();
		double[] low = {Double.MAX_VALUE, Double.MAX_VALUE};
		double[] high = {-Double.MAX_VALUE, -Double.MAX_VALUE};
		int size = DefaultVertexFormats.BLOCK.getNextOffset();
		for (int vertex = 0; vertex < buffer.getVertexCount(); vertex++) {
			for (int axis = 0; axis < 2; axis++) {
				double value = buffer.getByteBuffer().getFloat(vertex * size + 8 * axis);
				low[axis] = Math.min(low[axis], value);
				high[axis] = Math.max(high[axis], value);
			}
		}
		double x = (low[0] + high[0]) / 2.0 - pos.getX();
		double z = (low[1] + high[1]) / 2.0 - pos.getZ();
		AxisAlignedBB outline = BlockShapes.outline(client.theWorld, pos, state).bounds();
		return new double[] {Math.abs((outline.minX + outline.maxX) / 2.0 - x) * SIXTEENTHS, Math.abs((outline.minZ + outline.maxZ) / 2.0 - z)
				* SIXTEENTHS, Math.max(Math.abs(x - 0.5), Math.abs(z - 0.5)) * SIXTEENTHS};
	}
}
