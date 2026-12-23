package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;

/** Measures which blocks act on the player: which soul sand slows them, and which blocks they touch on the way. */
final class VersionTouchedBlocksGameTest implements ClientGameTest {
	private static final float EAST = -90.0F;
	/** The top of soul sand that replaces the ground. */
	private static final double ON_SOUL_SAND = Course.GROUND - 0.125;
	/** The vertical speed of a player who stands, without which they would not touch the ground. */
	private static final double GRAVITY = -0.08;
	/** What is left of the horizontal speed after a tick on ordinary ground, in the air, and in water. */
	private static final double GROUND_DRAG = 0.6 * 0.91;
	private static final double AIR_DRAG = 0.91;
	private static final double WATER_DRAG = 0.8;
	private static final BlockPos START = new BlockPos(-10, Course.GROUND, 0);
	private static final int LENGTH = 14;
	private static final double FALL = 3.0;
	private static final float FALLEN_BEFORE = 10.0F;
	/** What a fall of 13 blocks takes; the last 3 alone take nothing. */
	private static final float FALL_DAMAGE = 10.0F;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		checkSoulSand(context, course);
		checkCobweb(context, course);
		checkCorner(context, course);
		checkFalls(context, course);
		context.leaveWorld();
	}

	private static void checkSoulSand(final ClientGameTestContext context, final Course course) {
		BlockPos rows = START.down();
		course.fill(rows, rows.add(LENGTH, 0, 1), Blocks.soul_sand.getDefaultState());
		double middle = START.getZ() + 0.5;
		double seam = START.getZ() + 1.0;
		for (GameVersion version : Features.SOUL_SAND.versions()) {
			boolean newer = version == GameVersion.V26_4_1;
			Settings.choose(context, Features.SOUL_SAND, version);
			checkSpeed(context, course, version, "in the middle of soul sand", middle, 0.0, GROUND_DRAG * 0.4);
			checkSpeed(context, course, version, "on the seam", seam, 0.0, GROUND_DRAG * (newer ? 0.4 : 0.4 * 0.4));
			checkSpeed(context, course, version, "0.3 blocks above soul sand", middle, 0.3, AIR_DRAG * (newer ? 0.4 : 1.0));
			checkSpeed(context, course, version, "0.7 blocks above soul sand", middle, 0.7, AIR_DRAG);

			context.runOnClient(client -> client.thePlayer.capabilities.allowFlying = true);
			course.stand(START.getX() + 1.5, ON_SOUL_SAND, middle, EAST);
			context.runOnClient(client -> client.thePlayer.capabilities.isFlying = true);
			course.move(0.2, 0.0, 0.0);
			double flying = course.speed().xCoord;
			context.runOnClient(client -> client.thePlayer.capabilities.isFlying = false);
			LOGGER.info("Flying over soul sand in {} left {} of the speed", version.id(), flying / 0.2);
			check(newer == flying > 0.2 * GROUND_DRAG * 0.5, "flying right above soul sand should " + (newer ? "not " : "")
					+ "slow the player in " + version.id() + ", but left a speed of " + flying);
		}
		// In the water above it, the player's feet are in a block of water, which does not slow them.
		course.fill(START, START.add(LENGTH, 0, 1), Blocks.water.getDefaultState());
		for (GameVersion version : Features.SOUL_SAND.versions()) {
			Settings.choose(context, Features.SOUL_SAND, version);
			checkSpeed(context, course, version, "in water above soul sand", middle, 0.2, WATER_DRAG);
		}
		Settings.choose(context, Features.SOUL_SAND, GameVersion.VANILLA);
		course.stand(0.5, Course.GROUND, -1.5, EAST);
		course.clear(START, START.add(LENGTH, 0, 1));
	}

	/** Pushes the player by 0.2 blocks to the east from {@code height} above soul sand and checks what is left of that speed. */
	private static void checkSpeed(final ClientGameTestContext context, final Course course, final GameVersion version, final String where,
			final double z, final double height, final double left) {
		if (height > 0.0) {
			course.hover(START.getX() + 1.5, ON_SOUL_SAND + height, z, EAST);
			course.drop();
			course.move(0.2, 0.0, 0.0);
		} else {
			course.stand(START.getX() + 1.5, ON_SOUL_SAND, z, EAST);
			course.move(0.2, GRAVITY, 0.0);
		}
		double speed = course.speed().xCoord;
		LOGGER.info("A tick {} in {} left {} of the speed", where, version.id(), speed / 0.2);
		check(Math.abs(speed - 0.2 * left) < 1.0E-6, "a tick " + where + " should leave " + left + " of the speed in " + version.id()
				+ ", was " + speed / 0.2);
	}

	/** Moves the player three blocks past a cobweb at the feet, and along a row of soul sand, which has its own feature. */
	private static void checkCobweb(final ClientGameTestContext context, final Course course) {
		for (GameVersion version : Features.BLOCK_PATH.versions()) {
			boolean newer = version == GameVersion.V26_4_1;
			Settings.choose(context, Features.BLOCK_PATH, version);
			course.place(START.east(2), Blocks.web.getDefaultState());
			course.stand(START.getX() + 0.5, Course.GROUND, START.getZ() + 0.5, EAST);
			Vec3 moved = course.move(3.0, GRAVITY, 0.0);
			context.waitTick();
			double speed = course.speed().xCoord;
			LOGGER.info("Moved by {} past a cobweb in {}, the player had a speed of {} a tick later", moved.xCoord, version.id(), speed);
			check(moved.xCoord == 3.0, "the player should move past the cobweb, but moved by " + moved.xCoord);
			check(newer ? speed == 0.0 : speed > 0.8, "a cobweb on the way should " + (newer ? "" : "not ") + "stop the player in "
					+ version.id() + ", whose speed was " + speed);
			course.clear(START, START.east(4));

			course.fill(START.down(), START.add(4, -1, 0), Blocks.soul_sand.getDefaultState());
			course.stand(START.getX() + 0.5, ON_SOUL_SAND, START.getZ() + 0.5, EAST);
			course.move(3.0, GRAVITY, 0.0);
			speed = course.speed().xCoord;
			LOGGER.info("Moved by 3 along soul sand in {}, the player had a speed of {}", version.id(), speed);
			check(Math.abs(speed - 3.0 * GROUND_DRAG * 0.4) < 1.0E-6, "only the soul sand at the end of the way should slow the player in "
					+ version.id() + ", whose speed was " + speed);
			course.stand(0.5, Course.GROUND, 0.5, EAST);
			course.clear(START, START.east(4));
		}
		Settings.choose(context, Features.BLOCK_PATH, GameVersion.VANILLA);
	}

	/** Moves the player past a cobweb that is only on the way if they move to the east before they move to the south. */
	private static void checkCorner(final ClientGameTestContext context, final Course course) {
		Settings.choose(context, Features.BLOCK_PATH, GameVersion.V26_4_1);
		course.place(START.east(), Blocks.web.getDefaultState());
		for (GameVersion order : Features.COLLISION_ORDER.versions()) {
			Settings.choose(context, Features.COLLISION_ORDER, order);
			for (boolean south : new boolean[] {true, false}) {
				course.stand(START.getX() + 0.5, Course.GROUND, START.getZ() + 0.5, EAST);
				course.move(south ? 1.0 : 2.0, GRAVITY, south ? 2.0 : 1.0);
				context.waitTick();
				double speed = course.speed().zCoord;
				boolean aroundWeb = south && order == GameVersion.V26_4_1;
				LOGGER.info("Moved around a corner, {} farther, with the order of {}, the player had a speed of {} a tick later",
						south ? "south" : "east", order.id(), speed);
				check(speed == 0.0 != aroundWeb, "a cobweb to the east should " + (aroundWeb ? "not " : "") + "stop a player who moves farther "
						+ (south ? "south" : "east") + " with the order of " + order.id() + ", whose speed was " + speed);
			}
		}
		Settings.choose(context, Features.COLLISION_ORDER, GameVersion.VANILLA);
		Settings.choose(context, Features.BLOCK_PATH, GameVersion.VANILLA);
		course.stand(0.5, Course.GROUND, 0.5, EAST);
		course.clear(START, START.east());
	}

	/** Lets the player land after a fall of 13 blocks, with a block beside the last 3 of them that they are above and then below. */
	private static void checkFalls(final ClientGameTestContext context, final Course course) {
		IBlockState ladder = Blocks.ladder.getDefaultState().withProperty(BlockLadder.FACING, EnumFacing.WEST);
		for (GameVersion version : Features.BLOCK_PATH.versions()) {
			boolean newer = version == GameVersion.V26_4_1;
			Settings.choose(context, Features.BLOCK_PATH, version);
			checkFall(context, course, version, "onto the ground", Blocks.air.getDefaultState(), 0.5, FALL_DAMAGE);
			checkFall(context, course, version, "through a cobweb", Blocks.web.getDefaultState(), 0.5, newer ? 0.0F : FALL_DAMAGE);
			checkFall(context, course, version, "past a ladder", ladder, 0.5, newer ? 0.0F : FALL_DAMAGE);
			// The feet are outside of the ladder's block, and only the player's side is in it.
			checkFall(context, course, version, "with a side past a ladder", ladder, -0.2, FALL_DAMAGE);
		}
		Settings.choose(context, Features.BLOCK_PATH, GameVersion.VANILLA);
	}

	private static void checkFall(final ClientGameTestContext context, final Course course, final GameVersion version, final String where,
			final IBlockState block, final double x, final float damage) {
		course.hover(START.getX() + x, Course.GROUND + FALL, START.getZ() + 0.5, EAST);
		course.place(START.up(2), block);
		context.runOnServer(server -> {
			EntityPlayerMP player = GameRuleValues.player(server);
			player.setHealth(player.getMaxHealth());
			player.hurtResistantTime = 0;
			player.fallDistance = FALLEN_BEFORE;
		});
		course.drop();
		course.move(0.0, -FALL, 0.0);
		GameRuleValues.waitForServer(context, 5);
		float lost = context.computeOnServer(server -> {
			EntityPlayerMP player = GameRuleValues.player(server);
			return player.getMaxHealth() - player.getHealth();
		});
		LOGGER.info("Falling {} in {} took {} health", where, version.id(), lost);
		check(lost == damage, "falling " + where + " should take " + damage + " health in " + version.id() + ", took " + lost);
		course.clear(START, START.up(2));
	}
}
