package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.PlayerCollision;
import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockSnow;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;

/** Measures how blocks stop, lift, hold, slow, and carry the player, and when the client tells the server about it. */
final class VersionCollisionGameTest implements ClientGameTest {
	private static final double PRECISION = 1.0E-6;
	private static final float EAST = -90.0F;
	private static final double HALF_WIDTH = 0.3;
	/** The vertical speed of a player who stands, without which they would not touch the ground. */
	private static final double GRAVITY = -0.08;
	/** A block that stands in the way of the player. */
	private static final BlockPos WALL = new BlockPos(10, Course.GROUND, 0);
	private static final IBlockState STONE = Blocks.stone.getDefaultState();
	private static final IBlockState AIR = Blocks.air.getDefaultState();
	/** Half of the size of the field with random blocks, and how many movements are compared there. */
	private static final int FIELD = 4;
	private static final int RANDOM_MOVEMENTS = 20000;

	/** Snow of four layers, whose collision box is 0.375 blocks high. */
	private static final IBlockState SNOW = Blocks.snow_layer.getDefaultState().withProperty(BlockSnow.LAYERS, 4);

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		checkCorner(context, course);
		checkSteps(context, course);
		checkRandomSteps(context, course);
		checkSneakingEdge(context, course);
		checkIce(context, course);
		checkLadder(context, course);
		checkPositionPackets(context, course);
		context.leaveWorld();
	}

	/**
	 * Moves the player by (0.3, 0.5) towards the corner of a pillar 0.1 blocks away. East first, the player slides along its
	 * side and is stopped to the south; south first, which is the longer way, it is the other way around. Then moves them by
	 * (0.45, 0.5) beside the last 0.15 blocks of the pillar: only south first, they get around it.
	 */
	private static void checkCorner(final ClientGameTestContext context, final Course course) {
		course.fill(WALL, WALL.up(), STONE);
		for (GameVersion steps : Features.STEP_UP.versions()) {
			Settings.choose(context, Features.STEP_UP, steps);
			checkCorner(context, course, GameVersion.V1_8_9, 0.3, 0.1);
			checkCorner(context, course, GameVersion.V26_4_1, 0.1, 0.5);
			checkEnd(context, course, GameVersion.V1_8_9, 0.01);
			checkEnd(context, course, GameVersion.V26_4_1, 0.45);
		}
		Settings.choose(context, Features.STEP_UP, GameVersion.VANILLA);
		course.clear(WALL, WALL.up());
	}

	private static void checkCorner(final ClientGameTestContext context, final Course course, final GameVersion version, final double x,
			final double z) {
		Settings.choose(context, Features.COLLISION_ORDER, version);
		course.stand(WALL.getX() - HALF_WIDTH - 0.1, Course.GROUND, WALL.getZ() - HALF_WIDTH - 0.1, 0.0F);
		Vec3 moved = course.move(0.3, 0.0, 0.5);
		LOGGER.info("Into a corner with the order of {}: {}", version.id(), moved);
		check(isAt(moved, x, 0.0, z), "the corner should leave the player at (" + x + ", " + z + ") in " + version.id() + ", was " + moved);
		course.checkServerAgrees("in the corner of " + version.id());
		Settings.choose(context, Features.COLLISION_ORDER, GameVersion.VANILLA);
	}

	/** The server moves the player the same way again, and would put them back if it did not get around the pillar too. */
	private static void checkEnd(final ClientGameTestContext context, final Course course, final GameVersion version, final double x) {
		Settings.choose(context, Features.COLLISION_ORDER, version);
		course.stand(WALL.getX() - HALF_WIDTH - 0.01, Course.GROUND, WALL.getZ() + 1.0 + HALF_WIDTH - 0.15, 0.0F);
		Vec3 moved = course.move(0.45, 0.0, 0.5);
		LOGGER.info("Around the end of a pillar with the order of {}: {}", version.id(), moved);
		check(isAt(moved, x, 0.0, 0.5), "the end of the pillar should leave the player at (" + x + ", 0.5) in " + version.id() + ", was "
				+ moved);
		course.checkServerAgrees("at the end of the pillar in " + version.id());
		Settings.choose(context, Features.COLLISION_ORDER, GameVersion.VANILLA);
	}

	private static void checkSteps(final ClientGameTestContext context, final Course course) {
		IBlockState bed = Blocks.bed.getDefaultState();
		IBlockState slab = Blocks.stone_slab.getDefaultState();
		// Walking into a bed, which is 9/16 high, and into a slab.
		checkStep(context, course, bed, 0.0, GRAVITY, 0.0, 0.5625, 0.5625);
		checkStep(context, course, slab, 0.0, GRAVITY, 0.5, 0.5, 0.5);
		// Landing in front of a whole block, whose top is 0.55 and 0.48 blocks above the player before the landing.
		checkStep(context, course, STONE, 0.45, -0.5, 0.0, 1.0, 0.0);
		checkStep(context, course, STONE, 0.52, -0.55, 1.0, 1.0, 0.0);
		// Landing in front of a slab: up from the ground, or from before the landing.
		checkStep(context, course, slab, 0.2, -0.3, 0.5, 0.5, 0.5);
		// Jumping against a slab lifts the player 0.42 blocks, and all versions put them onto it.
		checkStep(context, course, slab, 0.0, 0.42, 0.5, 0.5, 0.5);
		course.clear(WALL, WALL);

		// With a ceiling 1.9 blocks above the slab there is no room for all of 1.8.9's 0.6 blocks, but for the slab.
		course.fill(WALL.add(-1, 2, 0), WALL.add(0, 2, 0), Blocks.stone_slab.getStateFromMeta(8));
		checkStep(context, course, slab, 0.0, GRAVITY, 0.5, 0.5, 0.5);
		course.clear(WALL.add(-1, 0, 0), WALL.up(2));
	}

	/** Moves the player from {@code height} above the ground by 0.3 to the east into {@code block} and checks how high they end up. */
	private static void checkStep(final ClientGameTestContext context, final Course course, final IBlockState block, final double height,
			final double fall, final double in1710, final double in189, final double in2641) {
		course.place(WALL, block);
		for (GameVersion order : Features.COLLISION_ORDER.versions()) {
			Settings.choose(context, Features.COLLISION_ORDER, order);
			for (GameVersion version : Features.STEP_UP.versions()) {
				double expected = version == GameVersion.V1_7_10 ? in1710 : version == GameVersion.V1_8_9 ? in189 : in2641;
				Settings.choose(context, Features.STEP_UP, version);
				course.stand(WALL.getX() - HALF_WIDTH - 0.01, Course.GROUND, WALL.getZ() + 0.5, EAST);
				if (height > 0.0) {
					course.lift(height);
				}
				course.move(0.3, fall, 0.0);
				Vec3 end = course.position();
				LOGGER.info("From {} by {} into {} in {}, {}: {}", height, fall, block, version.id(), order.id(), end.yCoord - Course.GROUND);
				check(Math.abs(end.yCoord - Course.GROUND - expected) < PRECISION, "into " + block + " from " + height + " by " + fall
						+ ", the player should be at " + expected + " in " + version.id() + ", was " + (end.yCoord - Course.GROUND));
				course.checkServerAgrees("after moving into " + block + " in " + version.id());
			}
		}
		Settings.choose(context, Features.STEP_UP, GameVersion.VANILLA);
		Settings.choose(context, Features.COLLISION_ORDER, GameVersion.VANILLA);
	}

	/**
	 * Compares this mod's version of 1.8.9's collision, which only runs together with a newer order, with 1.8.9's own among
	 * random slabs, stairs, snow, fences, and blocks.
	 */
	private static void checkRandomSteps(final ClientGameTestContext context, final Course course) {
		Random random = new Random(189L);
		BlockPos center = new BlockPos(0, Course.GROUND, 20);
		IBlockState[] blocks = {AIR, AIR, AIR, AIR, STONE, Blocks.stone_slab.getDefaultState(), Blocks.stone_slab.getStateFromMeta(8),
				Blocks.oak_stairs.getDefaultState(), Blocks.oak_stairs.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.EAST),
				Blocks.snow_layer.getDefaultState().withProperty(BlockSnow.LAYERS, 5), Blocks.oak_fence.getDefaultState(),
				Blocks.bed.getDefaultState()};
		Map<BlockPos, IBlockState> field = new LinkedHashMap<>();
		for (BlockPos pos : BlockPos.getAllInBox(center.add(-FIELD, 0, -FIELD), center.add(FIELD, 3, FIELD))) {
			field.put(pos, blocks[random.nextInt(blocks.length)]);
		}
		course.place(field);
		context.waitTicks(1);
		int stepped = context.computeOnClient(client -> {
			EntityPlayerSP player = client.thePlayer;
			int steps = 0;
			for (int i = 0; i < RANDOM_MOVEMENTS; i++) {
				double x = center.getX() + (random.nextDouble() - 0.5) * 2.0 * FIELD;
				// On every eighth of a block, so that the player often stands on something.
				double y = Course.GROUND + random.nextInt(24) / 8.0;
				double z = center.getZ() + (random.nextDouble() - 0.5) * 2.0 * FIELD;
				player.setPosition(x, y, z);
				if (!client.theWorld.getCollidingBoundingBoxes(player, player.getEntityBoundingBox()).isEmpty()) {
					continue;
				}
				player.onGround = random.nextBoolean();
				Vec3 movement = new Vec3(random.nextDouble() - 0.5, (random.nextDouble() - 0.7) * 0.7, random.nextDouble() - 0.5);
				AxisAlignedBB box = player.getEntityBoundingBox();
				Vec3 mine = PlayerCollision.collide(player, movement, client.theWorld.getCollidingBoundingBoxes(player,
						box.addCoord(movement.xCoord, movement.yCoord, movement.zCoord)));
				boolean onGround = player.onGround;
				player.moveEntity(movement.xCoord, movement.yCoord, movement.zCoord);
				AxisAlignedBB end = player.getEntityBoundingBox();
				Vec3 vanilla = new Vec3(end.minX - box.minX, end.minY - box.minY, end.minZ - box.minZ);
				check(mine.distanceTo(vanilla) < PRECISION, "from " + box + (onGround ? " on the ground" : "") + " by " + movement
						+ ", 1.8.9 moves the player by " + vanilla + ", but this mod's version of it by " + mine);
				if (vanilla.yCoord > 0.0 && vanilla.yCoord > movement.yCoord) {
					steps++;
				}
			}
			player.motionX = 0.0;
			player.motionY = 0.0;
			player.motionZ = 0.0;
			return steps;
		});
		LOGGER.info("The player stepped up in {} of {} random movements", stepped, RANDOM_MOVEMENTS);
		check(stepped > RANDOM_MOVEMENTS / 200, "random movements should often step up");
		course.clear(center.add(-FIELD, 0, -FIELD), center.add(FIELD, 3, FIELD));
	}

	private static void checkSneakingEdge(final ClientGameTestContext context, final Course course) {
		// A drop by a whole block in every direction but one, where snow makes two smaller ones of it.
		course.place(WALL, STONE);
		course.place(WALL.east(), SNOW);
		context.holdKey(settings -> settings.keyBindSneak);
		for (GameVersion version : Features.SNEAK_EDGE.versions()) {
			boolean newer = version == GameVersion.V26_4_1;
			Settings.choose(context, Features.SNEAK_EDGE, version);
			course.stand(WALL.getX() + 0.5, WALL.getY() + 1.0, WALL.getZ() + 0.5, EAST);
			context.holdKey(settings -> settings.keyBindForward);
			context.waitTicks(40);
			// While the keys are still held: the player keeps some speed at the edge, which would carry them over it.
			double height = course.position().yCoord - WALL.getY();
			double onServer = course.positionOnServer().yCoord - WALL.getY();
			context.releaseKey(settings -> settings.keyBindForward);
			LOGGER.info("Sneaking off a block over snow in {}: {}, {} on the server", version.id(), height, onServer);
			double expected = newer ? 1.0 : 0.0;
			check(Math.abs(height - expected) < PRECISION && Math.abs(onServer - expected) < PRECISION, "sneaking off a block over snow "
					+ "should end at " + expected + " in " + version.id() + ", was " + height + " and " + onServer);

			// 0.35 blocks further than the edge: right above the block, in the air, going up, and flying.
			checkEdge(context, course, version, 0.0, GRAVITY, false, true);
			checkEdge(context, course, version, 0.1, -0.05, false, newer);
			checkEdge(context, course, version, 0.7, -0.05, false, false);
			checkEdge(context, course, version, 0.0, 0.42, false, !newer);
			checkEdge(context, course, version, 0.1, -0.05, true, false);
		}
		context.releaseKey(settings -> settings.keyBindSneak);
		Settings.choose(context, Features.SNEAK_EDGE, GameVersion.VANILLA);
		course.clear(WALL, WALL.east());
	}

	/** Moves the sneaking player over the edge of a block in one tick and checks whether they are held on it. */
	private static void checkEdge(final ClientGameTestContext context, final Course course, final GameVersion version, final double height,
			final double y, final boolean flying, final boolean held) {
		double edge = WALL.getX();
		// Off the block's other side, where there is nothing below but the ground.
		course.stand(edge + HALF_WIDTH, WALL.getY() + 1.0, WALL.getZ() + 0.5, EAST);
		if (height > 0.0) {
			course.lift(height);
		}
		context.runOnClient(client -> client.thePlayer.capabilities.isFlying = flying);
		Vec3 moved = course.move(-0.95, y, 0.0);
		context.runOnClient(client -> client.thePlayer.capabilities.isFlying = false);
		// Every step back is 0.05 blocks, and vanilla lets go once the box has nothing below it.
		boolean stayed = moved.xCoord > -0.65;
		LOGGER.info("Sneaking over an edge from {} by {} in {}: {}", height, y, version.id(), moved.xCoord);
		check(stayed == held, "from " + height + " by " + y + (flying ? " while flying" : "") + ", sneaking should "
				+ (held ? "" : "not ") + "hold the player on the edge in " + version.id() + ", but they moved " + moved.xCoord);
		if (height == 0.0 && !flying) {
			course.checkServerAgrees("after moving over an edge by " + y + " in " + version.id());
		}
	}

	/**
	 * Slides the player along a row of ice with the center over the trench beside it. The block under the center is air,
	 * which slows them like an ordinary block. Then lets them slide off the end of the row, whose ice still counts in the
	 * tick after it.
	 */
	private static void checkIce(final ClientGameTestContext context, final Course course) {
		BlockPos row = new BlockPos(0, Course.GROUND - 1, -10);
		int length = 12;
		course.fill(row, row.east(length), Blocks.ice.getDefaultState());
		course.fill(row.add(0, -1, 1), row.add(length, 0, 1), AIR);
		course.fill(row.add(-3, -1, 0), row.add(-1, 0, 0), AIR);
		double[] slid = new double[2];
		double[] speed = new double[2];
		for (GameVersion version : Features.MOVEMENT_BLOCK.versions()) {
			int i = version == GameVersion.V26_4_1 ? 1 : 0;
			Settings.choose(context, Features.MOVEMENT_BLOCK, version);
			course.stand(row.getX() + 1.5, Course.GROUND, row.getZ() + 1.0 + HALF_WIDTH - 0.05, EAST);
			double start = course.position().xCoord;
			course.move(0.4, GRAVITY, 0.0);
			context.waitTicks(39);
			slid[i] = course.position().xCoord - start;

			course.stand(row.getX() + 0.1, Course.GROUND, row.getZ() + 0.5, EAST);
			course.move(-0.5, GRAVITY, 0.0);
			context.waitTick();
			speed[i] = context.computeOnClient(client -> client.thePlayer.motionX);
			LOGGER.info("On the edge of ice in {}, the player slid {} blocks, and had a speed of {} after its end", version.id(), slid[i],
					speed[i]);
			course.stand(0.5, Course.GROUND, 0.5, EAST);
		}
		// 0.4 blocks per tick, which fall by the factor 0.6 * 0.91 of air and 0.98 * 0.91 of ice.
		check(slid[0] > 0.86 && slid[0] < 0.89, "in 1.8.9 the air under the center should stop the player after 0.87 blocks, was " + slid[0]);
		check(slid[1] > 3.6 && slid[1] < 3.7, "in 26.4.1 the ice should let the player slide 3.65 blocks, was " + slid[1]);
		// Both ticks on the ice's 0.98, or the second one on the 0.6 of air.
		check(Math.abs(speed[0] + 0.5 * 0.98 * 0.91 * 0.6 * 0.91) < 1.0E-4, "in 1.8.9 the ice should not count after its end, was " + speed[0]);
		check(Math.abs(speed[1] + 0.5 * 0.98 * 0.91 * 0.98 * 0.91) < 1.0E-4, "in 26.4.1 the ice should count once after its end, was "
				+ speed[1]);
		Settings.choose(context, Features.MOVEMENT_BLOCK, GameVersion.VANILLA);
		course.clear(row.add(-3, 0, 0), row.add(length, 1, 1));
	}

	/** Holds jump on a column of ladders for two seconds without walking into it. */
	private static void checkLadder(final ClientGameTestContext context, final Course course) {
		int height = 6;
		course.fill(WALL, WALL.up(height - 1), STONE);
		course.fill(WALL.north(), WALL.north().up(height - 1),
				Blocks.ladder.getDefaultState().withProperty(BlockLadder.FACING, EnumFacing.NORTH));
		double[] highest = new double[2];
		for (GameVersion version : Features.LADDER_JUMP.versions()) {
			int i = version == GameVersion.V26_4_1 ? 1 : 0;
			Settings.choose(context, Features.LADDER_JUMP, version);
			course.stand(WALL.getX() + 0.5, Course.GROUND, WALL.getZ() - 0.5, 0.0F);
			context.holdKey(settings -> settings.keyBindJump);
			for (int tick = 0; tick < 40; tick++) {
				context.waitTick();
				highest[i] = Math.max(highest[i], course.position().yCoord - Course.GROUND);
			}
			context.releaseKey(settings -> settings.keyBindJump);
			LOGGER.info("Holding jump on a ladder in {} got the player {} blocks up", version.id(), highest[i]);
			course.stand(0.5, Course.GROUND, 0.5, EAST);
		}
		check(Math.abs(highest[0] - JumpHeight.IN_1_8_9) < 1.0E-5, "in 1.8.9 the player should only jump on a ladder, was " + highest[0]);
		check(highest[1] > 4.5, "in 26.4.1 holding jump should climb the ladder, was " + highest[1]);
		Settings.choose(context, Features.LADDER_JUMP, GameVersion.VANILLA);
		course.clear(WALL.north(), WALL.up(height));
	}

	/** Moves the resting player by small distances and looks when the client reports the position. */
	private static void checkPositionPackets(final ClientGameTestContext context, final Course course) {
		Feature feature = Features.POSITION_PACKETS;
		Settings.choose(context, feature, GameVersion.V1_8_9);
		check(ticksUntilReport(context, course, 0.031) == 1, "in 1.8.9 a movement by 0.031 blocks should be reported at once");
		check(ticksUntilReport(context, course, 0.029) == 21, "in 1.8.9 a movement by 0.029 blocks should be reported in the 21st tick");
		Settings.choose(context, feature, GameVersion.V26_4_1);
		check(ticksUntilReport(context, course, 0.00021) == 1, "in 26.4.1 a movement by 0.00021 blocks should be reported at once");
		check(ticksUntilReport(context, course, 0.00019) == 20, "in 26.4.1 a movement by 0.00019 blocks should be reported in the 20th tick");
		Settings.choose(context, feature, GameVersion.VANILLA);
	}

	private static int ticksUntilReport(final ClientGameTestContext context, final Course course, final double distance) {
		Field reported = GameRuleValues.field(EntityPlayerSP.class, "lastReportedPosX");
		Field ticksSince = GameRuleValues.field(EntityPlayerSP.class, "positionUpdateTicks");
		course.stand(0.5, Course.GROUND, 0.5, EAST);
		double target = context.computeOnClient(client -> {
			EntityPlayerSP player = client.thePlayer;
			try {
				reported.setDouble(player, player.posX);
				ticksSince.setInt(player, 0);
			} catch (IllegalAccessException e) {
				throw new AssertionError(e);
			}
			player.setPosition(player.posX + distance, player.posY, player.posZ);
			return player.posX;
		});
		for (int tick = 1; tick <= 40; tick++) {
			context.waitTick();
			double known = context.computeOnClient(client -> {
				try {
					return reported.getDouble(client.thePlayer);
				} catch (IllegalAccessException e) {
					throw new AssertionError(e);
				}
			});
			if (Math.abs(known - target) < PRECISION) {
				LOGGER.info("A movement by {} blocks was reported in tick {}", distance, tick);
				check(Math.abs(course.positionOnServer().xCoord - target) < PRECISION, "the server should get the position");
				return tick;
			}
		}
		throw new AssertionError("a movement by " + distance + " blocks should be reported within 40 ticks");
	}

	private static boolean isAt(final Vec3 moved, final double x, final double y, final double z) {
		return moved.distanceTo(new Vec3(x, y, z)) < PRECISION;
	}
}
