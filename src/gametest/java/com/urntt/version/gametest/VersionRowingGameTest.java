package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.Course.GROUND;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.boat.Boats;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/**
 * Rows newer boats on water and on land, and lets empty ones float, sink, and fall. The expected ways are those of 26.4.1's
 * boats at the same places, measured in its own client.
 */
final class VersionRowingGameTest implements ClientGameTest {
	private static final double PRECISION = 5.0E-4;
	/** How far a boat may still rise and sink after it was put into the water. */
	private static final double BOBBING = 0.01;
	/** Where a boat floats in still water, whose surface is 8/9 of a block high. */
	private static final double AFLOAT = GROUND - 1 + 0.52326;
	private static final double START = 20.5;
	private static final int SETTLE_TICKS = 5;
	/** How long rowing may take to begin after a key is pressed. */
	private static final int FIRST_TICKS = 3;
	private static final int COAST_TICKS = 10;
	private static final int EAST = 8;
	private static final int NORTH = 9;
	private static final int SOUTH = 60;
	/** Where the player waits, out of the reach of boats and water. */
	private static final double ASIDE = -20.5;

	private Course course;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		this.course = new Course(context);
		context.runCommand("gamemode 1 @p");
		Settings.choose(context, Features.BOATS, GameVersion.V26_4_1);
		this.checkWater(context);
		this.checkCrash(context);
		this.checkLand(context);
		this.checkFalling(context);
		this.checkDiving(context);
		this.checkCurrent(context);
		this.checkPushing(context);
		this.checkVanilla(context);
		clean(context);
		context.leaveWorld();
	}

	private void floor(final IBlockState state) {
		this.course.fill(new BlockPos(-EAST, GROUND - 1, NORTH), new BlockPos(EAST, GROUND - 1, SOUTH), state);
	}

	/** Each row: the tick, how far the boat has come to the east and south by then, and how far it has turned. */
	private void checkWater(final ClientGameTestContext context) {
		this.floor(Blocks.water.getDefaultState());
		board(context, 0.5, AFLOAT, START, 0.0F);
		List<double[]> way = row(context, 39, settings -> settings.keyBindForward);
		expect("rowing", way, new double[][] {
				{1, 0.0, 0.04, 0.0}, {2, 0.0, 0.116, 0.0}, {3, 0.0, 0.2244, 0.0}, {9, 0.0, 1.39471, 0.0}, {19, 0.0, 4.48631, 0.0},
				{29, 0.0, 8.16956, 0.0}, {39, 0.0, 12.05912, 0.0}});
		// Without the oars, water takes a tenth of the speed in each tick.
		context.waitTicks(1);
		double[] coast = new double[COAST_TICKS];
		double at = place(context)[2];
		for (int tick = 0; tick < COAST_TICKS; tick++) {
			context.waitTick();
			coast[tick] = place(context)[2] - at;
			at += coast[tick];
			check(coast[0] > 0.3 && (tick == 0 || near(coast[tick], coast[tick - 1] * 0.9)), "a boat should coast, but went " + Arrays.toString(coast));
		}
		GameRuleValues.waitForServer(context, 2);
		double[] onClient = place(context);
		context.runOnServer(server -> {
			Entity boat = player(server).ridingEntity;
			check(Math.abs(boat.posZ - onClient[2]) < 0.2 && near(boat.posX, onClient[0]) && Math.abs(boat.posY - onClient[1]) < BOBBING,
					"the server's boat should follow to " + Arrays.toString(onClient) + ", but is at " + boat.getPositionVector());
		});

		board(context, 0.5, AFLOAT, START, 0.0F);
		double[][] turns = {{1, 0.00009, 0.005, -1.0}, {4, 0.0027, 0.04512, -9.049}, {9, 0.03086, 0.16937, -34.8678},
				{14, 0.11602, 0.31506, -70.5891}, {19, 0.26342, 0.41712, -112.1577}};
		expect("turning to the left", row(context, 19, settings -> settings.keyBindLeft), turns);
		double look = context.computeOnClient(client -> (double) client.thePlayer.rotationYaw);
		check(near(look, place(context)[3]), "the player should turn with the boat to " + place(context)[3] + ", not to " + look);
		board(context, 0.5, AFLOAT, START, 0.0F);
		expect("turning to the right", row(context, 19, settings -> settings.keyBindRight),
				Arrays.stream(turns).map(turn -> new double[] {turn[0], -turn[1], turn[2], -turn[3]}).toArray(double[][]::new));
		board(context, 0.5, AFLOAT, START, 0.0F);
		expect("rowing back", row(context, 18, settings -> settings.keyBindBack), new double[][] {
				{1, 0.0, -0.005, 0.0}, {3, 0.0, -0.02805, 0.0}, {8, 0.0, -0.14371, 0.0}, {13, 0.0, -0.31439, 0.0}, {18, 0.0, -0.51755, 0.0}});
		board(context, 0.5, AFLOAT, START, 0.0F);
		expect("rowing around", row(context, 19, settings -> settings.keyBindForward, settings -> settings.keyBindLeft), new double[][] {
				{1, 0.00069, 0.03999, -1.0}, {4, 0.0216, 0.36093, -9.049}, {9, 0.24689, 1.35495, -34.8678},
				{14, 0.92815, 2.52044, -70.5891}, {19, 2.10733, 3.33699, -112.1577}});
		board(context, 0.5, AFLOAT, START, 0.0F);
		expect("rowing and braking", row(context, 4, settings -> settings.keyBindForward, settings -> settings.keyBindBack),
				new double[][] {{1, 0.0, 0.035, 0.0}, {2, 0.0, 0.1015, 0.0}, {4, 0.0, 0.31671, 0.0}});
		board(context, 0.5, AFLOAT, START, 0.0F);
		context.holdKey(settings -> settings.keyBindLeft);
		context.holdKey(settings -> settings.keyBindRight);
		context.waitTicks(SETTLE_TICKS);
		context.releaseKey(settings -> settings.keyBindLeft);
		context.releaseKey(settings -> settings.keyBindRight);
		double[] still = place(context);
		check(near(still[0], 0.5) && Math.abs(still[1] - AFLOAT) < BOBBING && near(still[2], START) && near(still[3], 0.0),
				"a boat should not move while its player wants to turn both ways, but went to " + Arrays.toString(still));
		double height = context.computeOnClient(client -> client.thePlayer.posY - client.thePlayer.ridingEntity.posY);
		check(near(height, -0.4125), "the player should sit at the boat's height -0.4125, not " + height);
	}

	/** Vanilla breaks a boat that bumps into something. */
	private void checkCrash(final ClientGameTestContext context) {
		this.course.fill(new BlockPos(-2, GROUND, 40), new BlockPos(2, GROUND, 40), Blocks.stone.getDefaultState());
		board(context, 0.5, AFLOAT, 30.5, 0.0F);
		context.holdKey(settings -> settings.keyBindForward);
		context.waitTicks(40);
		context.releaseKey(settings -> settings.keyBindForward);
		double[] place = place(context);
		check(near(place[2], 40.0 - Boats.WIDTH / 2.0), "the boat should stop at the wall, but went to " + place[2]);
		context.runOnServer(server -> check(player(server).ridingEntity instanceof EntityBoat && !hasItems(world(server)),
				"the boat should stay whole"));
		this.course.fill(new BlockPos(-2, GROUND, 40), new BlockPos(2, GROUND, 40), Blocks.air.getDefaultState());
	}

	private static boolean hasItems(final World world) {
		return world.loadedEntityList.stream().anyMatch(entity -> entity instanceof EntityItem);
	}

	private void checkLand(final ClientGameTestContext context) {
		this.floor(Blocks.stone.getDefaultState());
		board(context, 0.0, GROUND, START, 0.0F);
		expect("rowing on stone", row(context, 19, settings -> settings.keyBindForward), new double[][] {
				{1, 0.0, 0.04, 0.0}, {4, 0.0, 0.26944, 0.0}, {9, 0.0, 0.75151, 0.0}, {19, 0.0, 1.75001, 0.0}});
		this.floor(Blocks.ice.getDefaultState());
		board(context, 0.0, GROUND, START, 0.0F);
		expect("rowing on ice", row(context, 19, settings -> settings.keyBindForward), new double[][] {
				{1, 0.0, 0.04, 0.0}, {4, 0.0, 0.39208, 0.0}, {9, 0.0, 1.70728, 0.0}, {19, 0.0, 6.7608, 0.0}});
		// Half on ice and half on stone, a boat slides as on something between them.
		this.course.fill(new BlockPos(-EAST, GROUND - 1, NORTH), new BlockPos(-1, GROUND - 1, SOUTH), Blocks.stone.getDefaultState());
		board(context, 0.0, GROUND, START, 0.0F);
		double speed = 0.0;
		double end = 0.0;
		for (int tick = 0; tick < 9; tick++) {
			speed = speed * (0.6F + 0.98F) / 2.0 + 0.04;
			end += speed;
		}
		expect("rowing on ice and stone", row(context, 9, settings -> settings.keyBindForward), new double[][] {{9, 0.0, end, 0.0}});
		this.floor(Blocks.soul_sand.getDefaultState());
		board(context, 0.0, GROUND - 0.125, START, 0.0F);
		expect("rowing on soul sand", row(context, 19, settings -> settings.keyBindForward), new double[][] {
				{1, 0.0, 0.04, 0.0}, {4, 0.0, 0.19396, 0.0}, {9, 0.0, 0.45706, 0.0}, {19, 0.0, 0.98338, 0.0}});
	}

	/** Each number of the expected ones is a height, from the start on. */
	private void checkFalling(final ClientGameTestContext context) {
		clean(context);
		// From here on the boats are empty. The player would push them, and be pushed by them, where the last boat left them.
		context.runCommand("tp @p " + ASIDE + " " + GROUND + " " + START);
		context.waitFor("the player beside the course", client -> Math.abs(client.thePlayer.posX - ASIDE) < 1.0);
		this.floor(Blocks.water.getDefaultState());
		expectHeights("falling into water", heights(context, 14.0, 60, 0.0), new double[][] {
				{1, 13.96}, {2, 13.88}, {10, 11.8}, {20, 5.6}, {22, 3.88}, {23, 3.5385}, {24, 3.53725}, {27, 3.52995}, {34, 3.52032},
				{45, 3.52382}, {60, 3.52319}});
		clean(context);
		this.floor(Blocks.stone.getDefaultState());
		expectHeights("falling on stone", heights(context, GROUND + 7.0, 25, 0.0), new double[][] {
				{1, GROUND + 6.96}, {10, GROUND + 4.8}, {18, GROUND + 0.16}, {19, GROUND}, {25, GROUND}});
		check(context.computeOnServer(server -> boats(world(server)).size() == 1 && !hasItems(world(server))), "no fall should break the boat");
		clean(context);
		context.runOnServer(server -> {
			EntityBoat boat = spawn(world(server), 0.5, GROUND, START, 0.0F);
			boat.motionZ = 0.5;
			move(boat, 1);
			check(near(boat.posZ, START + 0.3), "the boat should slide by 0.3 at first, not to " + boat.posZ);
			move(boat, 4);
			check(near(boat.posZ, START + 0.69168), "the boat should slide on, not to " + boat.posZ);
		});
		clean(context);
	}

	/** Water that covers a boat holds it down, and nobody stays in it for longer than 60 ticks. */
	private void checkDiving(final ClientGameTestContext context) {
		BlockPos corner = new BlockPos(-2, GROUND, 20);
		this.course.fill(corner, corner.add(4, 3, 4), Blocks.water.getDefaultState());
		expectHeights("sinking", heights(context, GROUND + 0.2, 10, 1.5), new double[][] {
				{1, GROUND + 0.17046}, {2, GROUND + 0.11877}, {3, GROUND + 0.05046}, {4, GROUND}, {10, GROUND}});
		clean(context);
		expectDrift(context, GROUND, 0.45, "under water");
		clean(context);
		context.runOnServer(server -> {
			EntityBoat boat = spawn(world(server), 0.5, GROUND, 22.5, 0.0F);
			EntityZombie zombie = new EntityZombie(world(server));
			zombie.setPosition(0.5, GROUND, 22.5);
			world(server).spawnEntityInWorld(zombie);
			check(!Boats.enter(zombie, boat), "nobody should enter a boat under water");
			zombie.mountEntity(boat);
			move(boat, 59);
			check(boat.riddenByEntity == zombie, "the zombie should stay in the boat for 59 ticks");
			move(boat, 1);
			check(boat.riddenByEntity == null, "the zombie should leave the boat after 60 ticks under water");
			zombie.setDead();
		});
		clean(context);
		// Not the block of flowing water, which would flow on until the boat is there.
		this.course.fill(corner, corner.add(4, 3, 4), Blocks.water.getDefaultState().withProperty(BlockLiquid.LEVEL, 3));
		expectHeights("sinking in a current", heights(context, GROUND + 0.5, 10, 2.0), new double[][] {
				{1, GROUND + 0.5 - 0.0007}, {2, GROUND + 0.5 - 0.0021}, {10, GROUND + 0.5 - 0.0385}});
		clean(context);
		expectDrift(context, GROUND + 0.5, 0.9, "in a current");
		clean(context);
		this.course.fill(corner, corner.add(4, 3, 4), Blocks.air.getDefaultState());
	}

	/** Where an empty boat under water goes that is pushed once. */
	private static void expectDrift(final ClientGameTestContext context, final double height, final double drag, final String where) {
		double way = context.computeOnServer(server -> {
			EntityBoat boat = spawn(world(server), 0.5, height, 22.5, 0.0F);
			boat.motionZ = 0.1;
			move(boat, 2);
			return boat.posZ - 22.5;
		});
		LOGGER.info("A push moved the boat {} by {}", where, way);
		check(near(way, 0.1 * drag * (1.0 + drag)), "a push should move the boat " + where + " by " + 0.1 * drag * (1.0 + drag) + ", not " + way);
	}

	/** Flowing water takes the boat along. */
	private void checkCurrent(final ClientGameTestContext context) {
		for (int level = 0; level < 8; level++) {
			this.course.fill(new BlockPos(-1, GROUND, 20 + level), new BlockPos(1, GROUND, 20 + level),
					Blocks.water.getDefaultState().withProperty(BlockLiquid.LEVEL, level));
		}
		context.runOnServer(server -> {
			EntityBoat boat = spawn(world(server), 0.5, GROUND + 0.6, 21.5, 0.0F);
			double[] ways = new double[10];
			for (int tick = 0; tick < ways.length; tick++) {
				double before = boat.posZ;
				move(boat, 1);
				ways[tick] = boat.posZ - before;
			}
			LOGGER.info("The current moved the boat by {}", Arrays.toString(ways));
			// It pushes by 0.014 in each tick and the water slows by a tenth.
			check(near(ways[0], 0.0126) && near(ways[1], 0.02394) && near(ways[2], 0.034146),
					"the current should push the boat, but it went " + Arrays.toString(ways));
		});
		clean(context);
		// With all that it has flowed to by now.
		this.course.fill(new BlockPos(-10, GROUND, 10), new BlockPos(10, GROUND, 37), Blocks.air.getDefaultState());
	}

	/** Two empty boats that touch push each other away. */
	private void checkPushing(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityBoat west = spawn(world(server), 0.5, GROUND, START, 0.0F);
			EntityBoat east = spawn(world(server), 1.5, GROUND, START, 0.0F);
			List<String> places = new ArrayList<>();
			for (int tick = 0; tick < 15; tick++) {
				move(west, 1);
				move(east, 1);
				places.add(String.format(Locale.ROOT, "%.5f %.5f", west.posX, east.posX));
			}
			LOGGER.info("The boats pushed each other to {}", places);
			check(places.get(0).equals("0.50000 1.53000") && places.get(1).equals("0.44000 1.60800") && places.get(4).equals("0.12584 1.91333")
					&& places.get(9).equals("-0.01327 2.01632"), "the boats should push each other away, but were at " + places);
		});
		clean(context);
	}

	/** Without the feature, a boat is vanilla's, which breaks. */
	private void checkVanilla(final ClientGameTestContext context) {
		this.floor(Blocks.water.getDefaultState());
		Settings.choose(context, Features.BOATS, GameVersion.VANILLA);
		context.runOnServer(server -> {
			EntityBoat boat = spawn(world(server), 0.5, AFLOAT, START, 0.0F);
			move(boat, 1);
			check(boat.width == 1.5F && boat.height == 0.6F, "a boat of 1.8.9 should be 1.5 wide and 0.6 high, not " + boat.width + " " + boat.height);
			world(server).setBlockState(new BlockPos(0, GROUND, START + 1.5), Blocks.stone.getDefaultState());
			boat.motionZ = 0.5;
			move(boat, 5);
			check(boat.isDead && hasItems(world(server)), "a boat of 1.8.9 should break at a wall");
			world(server).setBlockToAir(new BlockPos(0, GROUND, START + 1.5));
		});
		clean(context);
	}

	/** Heights of an empty boat in still air or water, one for each tick. */
	private static double[] heights(final ClientGameTestContext context, final double from, final int ticks, final double south) {
		return context.computeOnServer(server -> {
			EntityBoat boat = spawn(world(server), 0.5, from, START + south, 0.0F);
			double[] heights = new double[ticks + 1];
			heights[0] = boat.posY;
			for (int tick = 1; tick <= ticks; tick++) {
				move(boat, 1);
				heights[tick] = boat.posY;
			}
			return heights;
		});
	}

	private static void expectHeights(final String what, final double[] heights, final double[][] expected) {
		LOGGER.info("While {}, the boat was at {}", what, Arrays.toString(heights));
		for (double[] row : expected) {
			check(near(heights[(int) row[0]], row[1]),
					"while " + what + ", the boat should be at " + row[1] + " in tick " + (int) row[0] + ", not at " + heights[(int) row[0]]);
		}
	}

	/** Lets the world move the boat, as in each tick. */
	static void move(final EntityBoat boat, final int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			boat.worldObj.updateEntityWithOptionalForce(boat, true);
		}
	}

	/** Rows with the keys for these ticks from the first one on in which the boat moves. */
	@SafeVarargs
	private static List<double[]> row(final ClientGameTestContext context, final int ticks, final Function<GameSettings, KeyBinding>... keys) {
		double[] start = place(context);
		for (Function<GameSettings, KeyBinding> key : keys) {
			context.holdKey(key);
		}
		List<double[]> way = new ArrayList<>();
		for (int tick = 0; way.size() < ticks; tick++) {
			context.waitTick();
			double[] place = place(context);
			double[] step = {way.size() + 1, place[0] - start[0], place[2] - start[2], place[3] - start[3], place[1] - start[1]};
			if (!way.isEmpty() || step[1] != 0.0 || step[2] != 0.0) {
				way.add(step);
			}
			check(!way.isEmpty() || tick < FIRST_TICKS, "the boat should move");
		}
		for (Function<GameSettings, KeyBinding> key : keys) {
			context.releaseKey(key);
		}
		return way;
	}

	private static void expect(final String what, final List<double[]> way, final double[][] expected) {
		double[] last = way.get(way.size() - 1);
		LOGGER.info("After {} ticks of {}, the boat was at {}", way.size(), what, Arrays.toString(last));
		for (double[] row : expected) {
			double[] step = way.get((int) row[0] - 1);
			check(near(step[1], row[1]) && near(step[2], row[2]) && near(step[3], row[3]) && Math.abs(step[4]) < BOBBING, "after " + (int) row[0]
					+ " ticks of " + what + ", the boat should be at " + Arrays.toString(row) + ", not at " + Arrays.toString(step));
		}
	}

	private static boolean near(final double value, final double expected) {
		return Math.abs(value - expected) < PRECISION;
	}

	static EntityBoat spawn(final World world, final double x, final double y, final double z, final float heading) {
		EntityBoat boat = new EntityBoat(world, x, y, z);
		Boats.head(boat, heading);
		world.spawnEntityInWorld(boat);
		return boat;
	}

	/** Puts the player into a new boat that points to {@code heading}, as they look, and waits until it is at rest. */
	static void board(final ClientGameTestContext context, final double x, final double y, final double z, final float heading) {
		clean(context);
		context.runOnServer(server -> {
			EntityBoat boat = spawn(world(server), x, y, z, heading);
			check(Boats.enter(player(server), boat), "the player should get into the boat");
		});
		context.waitFor("the player in a boat", client -> client.thePlayer.ridingEntity instanceof EntityBoat);
		context.runOnClient(client -> {
			client.thePlayer.rotationYaw = heading;
			client.thePlayer.prevRotationYaw = heading;
		});
		context.waitTicks(SETTLE_TICKS);
	}

	/** Takes away all boats and what they dropped. */
	static void clean(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			player(server).mountEntity(null);
			boats(world(server)).forEach(Entity::setDead);
			world(server).loadedEntityList.stream().filter(entity -> entity instanceof EntityItem).forEach(Entity::setDead);
		});
		context.waitFor("no boats", client -> client.thePlayer.ridingEntity == null && boats(client.theWorld).isEmpty());
	}

	static List<EntityBoat> boats(final World world) {
		return world.getEntities(EntityBoat.class, boat -> !boat.isDead);
	}

	/** Where the player's boat is, and where it points. */
	private static double[] place(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			EntityBoat boat = (EntityBoat) client.thePlayer.ridingEntity;
			return new double[] {boat.posX, boat.posY, boat.posZ, Boats.heading(boat)};
		});
	}
}
