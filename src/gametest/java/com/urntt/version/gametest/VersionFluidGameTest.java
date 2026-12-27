package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

/** Measures how water and lava touch, slow, push, and lift the player. */
final class VersionFluidGameTest implements ClientGameTest {
	private static final float EAST = -90.0F;
	private static final double HALF_WIDTH = 0.3;
	/** How far the player's box reaches over the fluid beside the block they stand on. */
	private static final double OVERLAP = 0.05;
	/** The same where the player has to be in lava in 1.8.9 too, whose box for lava is 0.1 blocks narrower. */
	private static final double WIDE_OVERLAP = 0.2;
	private static final double SLAB = 0.5;
	private static final IBlockState STONE = Blocks.stone.getDefaultState();
	private static final IBlockState GLASS = Blocks.glass.getDefaultState();
	private static final BlockPos START = new BlockPos(-10, Course.GROUND, 0);
	private static final int LENGTH = 14;
	/** The level of a fluid that is a third of a block deep, which 26.4.1 lets a player stand in. */
	private static final int SHALLOW = 5;
	private static final int WATCHED_TICKS = 20;
	private static final int POWER_TICKS = 20000;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		context.runOnServer(server -> GameRuleValues.player(server).addPotionEffect(new PotionEffect(Potion.fireResistance.id, POWER_TICKS)));
		checkSinking(context, course);
		checkDescent(context, course);
		checkWaterCurrent(context, course);
		checkLavaCurrent(context, course);
		checkLadder(context, course);
		checkTouch(context, course);
		checkBoat(context, course);
		for (Block fluid : new Block[] {Blocks.water, Blocks.lava}) {
			checkJump(context, course, fluid);
			checkLedge(context, course, fluid);
		}
		checkLavaDrag(context, course);
		context.leaveWorld();
	}

	/** Lets the player sink in deep water for 15 ticks, at rest and while sprinting along a tunnel. */
	private static void checkSinking(final ClientGameTestContext context, final Course course) {
		int depth = 4;
		course.fill(START.add(-1, 0, -1), START.add(LENGTH, depth, 1), GLASS);
		course.fill(START, START.add(LENGTH - 1, depth - 1, 0), level(Blocks.water, 0));
		for (GameVersion drag : Features.WATER_SPRINT_DRAG.versions()) {
			for (GameVersion sinking : Features.WATER_SINKING.versions()) {
				Settings.choose(context, Features.WATER_SPRINT_DRAG, drag);
				Settings.choose(context, Features.WATER_SINKING, sinking);
				boolean newer = sinking == GameVersion.V26_4_1;
				course.hover(START.getX() + 0.5, START.getY() + 2.0, START.getZ() + 0.5, EAST);
				course.drop();
				context.waitTicks(15);
				double walking = course.speed().yCoord;

				course.hover(START.getX() + 0.5, START.getY() + 2.0, START.getZ() + 0.5, EAST);
				course.drop();
				context.holdKey(settings -> settings.keyBindForward);
				context.runOnClient(client -> client.thePlayer.setSprinting(true));
				context.waitTicks(15);
				double sprinting = course.speed().yCoord;
				double speed = course.speed().xCoord;
				context.releaseKey(settings -> settings.keyBindForward);
				LOGGER.info("In water with the drag of {} and the sinking of {}: sinking {}, and {} while sprinting with a speed of {}",
						drag.id(), sinking.id(), walking, sprinting, speed);
				// Towards 0.02 / 0.2 and 0.005 / 0.2, where the drag of 0.2 takes as much as sinking adds.
				double reached = 1.0 - Math.pow(0.8, 15);
				checkNear("sinking in water in " + sinking.id(), walking, (newer ? -0.025 : -0.1) * reached);
				checkNear("sinking while sprinting in " + sinking.id(), sprinting, newer ? 0.0 : -0.1 * reached);
				double drags = drag == GameVersion.V26_4_1 ? 0.9 : 0.8;
				checkNear("the speed of sprinting in water in " + drag.id(), speed,
						0.0196 * drags / (1.0 - drags) * (1.0 - Math.pow(drags, 15)));
			}
		}
		reset(context, Features.WATER_SPRINT_DRAG, Features.WATER_SINKING);
		course.clear(START.add(-1, 0, -1), START.add(LENGTH, depth, 1));
	}

	/** Lets the player sink in deep water for 15 ticks while they sneak, and does the same while they fly. */
	private static void checkDescent(final ClientGameTestContext context, final Course course) {
		int depth = 6;
		course.fill(START.add(-1, 0, -1), START.add(1, depth, 1), GLASS);
		course.fill(START, START.add(0, depth - 1, 0), level(Blocks.water, 0));
		double[] flying = new double[2];
		for (GameVersion version : Features.WATER_DESCEND.versions()) {
			boolean newer = version == GameVersion.V26_4_1;
			Settings.choose(context, Features.WATER_DESCEND, version);
			course.hover(START.getX() + 0.5, START.getY() + 4.0, START.getZ() + 0.5, EAST);
			course.drop();
			context.holdKey(settings -> settings.keyBindSneak);
			context.waitTicks(15);
			double speed = course.speed().yCoord;
			context.releaseKey(settings -> settings.keyBindSneak);

			course.hover(START.getX() + 0.5, START.getY() + 4.0, START.getZ() + 0.5, EAST);
			context.holdKey(settings -> settings.keyBindSneak);
			context.waitTicks(3);
			flying[newer ? 1 : 0] = course.speed().yCoord;
			context.releaseKey(settings -> settings.keyBindSneak);
			course.drop();
			LOGGER.info("Sneaking in water in {}: sinking {}, and {} while flying", version.id(), speed, flying[newer ? 1 : 0]);
			// Gravity takes 0.02 after water has kept 0.8 of the speed, the key 0.04 before.
			checkNear("sneaking in water in " + version.id(), speed, (newer ? -0.26 : -0.1) * (1.0 - Math.pow(0.8, 15)));
		}
		check(flying[0] < 0.0 && flying[0] == flying[1], "water should not change how fast a flying player descends, but it was " + flying[0]
				+ " and " + flying[1]);
		reset(context, Features.WATER_DESCEND);
		course.clear(START.add(-1, 0, -1), START.add(1, depth, 1));
	}

	/** Lets currents push the resting player: in a channel, and from below the feet beside a bed, which 1.8.9's box still touches. */
	private static void checkWaterCurrent(final ClientGameTestContext context, final Course course) {
		double[] fromBelow = new double[2];
		for (GameVersion version : Features.WATER_CURRENT.versions()) {
			int i = version == GameVersion.V26_4_1 ? 1 : 0;
			Settings.choose(context, Features.WATER_CURRENT, version);
			channel(course, Blocks.water, 1);
			for (GameVersion box : Features.FLUID_BOX.versions()) {
				for (GameVersion cutoff : Features.VELOCITY_CUTOFF.versions()) {
					Settings.choose(context, Features.FLUID_BOX, box);
					Settings.choose(context, Features.VELOCITY_CUTOFF, cutoff);
					double pushed = pushed(context, course, START.getX() + SHALLOW + 0.5, Course.GROUND);
					LOGGER.info("A current a third of a block deep pushed the player by {} in {} with the box of {} and the cutoff of {}", pushed,
							version.id(), box.id(), cutoff.id());
					check(i == 0 ? pushed > 1.05 && pushed < 1.2 : pushed > 0.35 && pushed < 0.42, "a shallow current should push the player by "
							+ "1.12 blocks in 1.8.9 and by 0.37 in 26.4.1, was " + pushed + " in " + version.id());
				}
			}
			reset(context, Features.FLUID_BOX, Features.VELOCITY_CUTOFF);
			clearChannel(course);

			course.place(START, Blocks.bed.getDefaultState());
			course.place(START.east(), level(Blocks.water, 4));
			course.place(START.east(2), level(Blocks.water, 3));
			fromBelow[i] = pushed(context, course, START.getX() + 1.0 + OVERLAP - HALF_WIDTH, Course.GROUND + 0.5625);
			LOGGER.info("A current below the feet pushed the player by {} in {}", fromBelow[i], version.id());
			course.clear(START, START.east(2));
		}
		check(fromBelow[0] < -0.1, "in 1.8.9 a current below the feet should push the player away, but moved them by " + fromBelow[0]);
		check(fromBelow[1] == 0.0, "in 26.4.1 a current below the feet should not push the player, but moved them by " + fromBelow[1]);
		reset(context, Features.WATER_CURRENT);
	}

	private static void checkLavaCurrent(final ClientGameTestContext context, final Course course) {
		channel(course, Blocks.lava, 2);
		for (GameVersion version : Features.LAVA_CURRENT.versions()) {
			Settings.choose(context, Features.LAVA_CURRENT, version);
			for (GameVersion cutoff : Features.VELOCITY_CUTOFF.versions()) {
				Settings.choose(context, Features.VELOCITY_CUTOFF, cutoff);
				double pushed = pushed(context, course, START.getX() + 1.5, Course.GROUND);
				LOGGER.info("Flowing lava pushed the player by {} in {} with the cutoff of {}", pushed, version.id(), cutoff.id());
				// With 1.8.9's cutoff, the weakest push is 0.0075 instead of 0.0045.
				double expected = version != GameVersion.V26_4_1 ? 0.0 : cutoff == GameVersion.V26_4_1 ? 0.093 : 0.13;
				check(Math.abs(pushed - expected) < 0.01 && pushed == 0.0 == (expected == 0.0), "flowing lava should push the player by " + expected
						+ " blocks in " + version.id() + " with the cutoff of " + cutoff.id() + ", was " + pushed);
			}
		}
		reset(context, Features.LAVA_CURRENT, Features.VELOCITY_CUTOFF);
		clearChannel(course);
	}

	/** Builds a channel in which {@code fluid} flows from a source to the east and gets lower by {@code step} levels per block. */
	private static void channel(final Course course, final Block fluid, final int step) {
		course.fill(START.add(-1, 0, -1), START.add(LENGTH, 0, 1), STONE);
		Map<BlockPos, IBlockState> blocks = new LinkedHashMap<>();
		for (int x = 0; x < LENGTH; x++) {
			blocks.put(START.east(x), x * step < 8 ? level(fluid, x * step) : Blocks.air.getDefaultState());
		}
		course.place(blocks);
	}

	private static void clearChannel(final Course course) {
		course.clear(START.add(-1, 0, -1), START.add(LENGTH, 0, 1));
	}

	/** How far to the east the player is pushed in 20 ticks. */
	private static double pushed(final ClientGameTestContext context, final Course course, final double x, final double y) {
		double z = START.getZ() + 0.5;
		course.put(x, y, z, EAST);
		course.stop(x, y, z);
		context.waitTicks(WATCHED_TICKS);
		return course.position().xCoord - x;
	}

	/** Walks into a ladder beside deep water, with the box reaching into the water. */
	private static void checkLadder(final ClientGameTestContext context, final Course course) {
		int height = 6;
		course.fill(START.east(), START.add(1, height, 0), STONE);
		course.fill(START, START.up(height), Blocks.ladder.getDefaultState().withProperty(BlockLadder.FACING, EnumFacing.WEST));
		course.fill(START.south(), START.add(0, height, 1), level(Blocks.water, 0));
		for (GameVersion version : Features.WATER_LADDER.versions()) {
			Settings.choose(context, Features.WATER_LADDER, version);
			course.stand(START.getX() + 0.5, Course.GROUND, START.getZ() + 1.0 + OVERLAP - HALF_WIDTH, EAST);
			double highest = highest(context, course, settings -> settings.keyBindForward);
			LOGGER.info("Walking into a ladder in water got the player {} blocks up in {}", highest, version.id());
			check(version == GameVersion.V26_4_1 ? highest > 2.0 : highest == 0.0,
					"a ladder in water should only climb in 26.4.1, but got the player " + highest + " blocks up in " + version.id());
		}
		reset(context, Features.WATER_LADDER);
		course.clear(START, START.add(1, height, 1));
	}

	/** Stands on blocks beside fluids and asks both sides what touches the player. */
	private static void checkTouch(final ClientGameTestContext context, final Course course) {
		for (GameVersion version : Features.FLUID_BOX.versions()) {
			boolean newer = version == GameVersion.V26_4_1;
			Settings.choose(context, Features.FLUID_BOX, version);
			checkTouch(context, course, version, Blocks.chest.getDefaultState(), 0.875, level(Blocks.water, 0), EntityPlayer::isInWater, newer);
			checkTouch(context, course, version, Blocks.bed.getDefaultState(), 0.5625, level(Blocks.water, 4), EntityPlayer::isInWater, !newer);
			checkTouch(context, course, version, Blocks.stone_slab.getDefaultState(), SLAB, level(Blocks.lava, 0), EntityPlayer::isInLava, newer);
			checkTouch(context, course, version, Blocks.stone_slab.getDefaultState(), SLAB, level(Blocks.water, 0), EntityPlayer::isInWater, true);
		}
		reset(context, Features.FLUID_BOX);
	}

	private static void checkTouch(final ClientGameTestContext context, final Course course, final GameVersion version,
			final IBlockState block, final double height, final IBlockState fluid, final Predicate<EntityPlayer> touches, final boolean expected) {
		String situation = "on " + block + " beside " + fluid + " with the box of " + version.id();
		course.place(START, block);
		course.place(START.east(), fluid);
		course.stand(START.getX() + 1.0 + OVERLAP - HALF_WIDTH, START.getY() + height, START.getZ() + 0.5, EAST);
		boolean onClient = context.computeOnClient(client -> touches.test(client.thePlayer));
		boolean onServer = context.computeOnServer(server -> touches.test(GameRuleValues.player(server)));
		LOGGER.info("Whether the fluid touches the player {}: {}, {} on the server", situation, onClient, onServer);
		check(onClient == expected && onServer == expected, "the fluid should " + (expected ? "" : "not ") + "touch the player " + situation
				+ ", was " + onClient + " and " + onServer + " on the server");
		course.stand(0.5, Course.GROUND, 0.5, EAST);
		course.clear(START, START.east());
	}

	/** Sits in a boat whose floor is below the surface of a pool. */
	private static void checkBoat(final ClientGameTestContext context, final Course course) {
		BlockPos center = START.add(3, 0, 3);
		course.fill(center.add(-3, 0, -3), center.add(3, 1, 3), STONE);
		course.fill(center.add(-2, 0, -2), center.add(2, 1, 2), level(Blocks.water, 0));
		Settings.choose(context, Features.FLUID_BOX, GameVersion.V26_4_1);
		context.runOnServer(server -> {
			World world = GameRuleValues.world(server);
			EntityBoat boat = new EntityBoat(world, center.getX() + 0.5, center.getY() + 2.0, center.getZ() + 0.5);
			world.spawnEntityInWorld(boat);
			GameRuleValues.player(server).mountEntity(boat);
		});
		context.waitFor("the player in a boat", client -> client.thePlayer.ridingEntity instanceof EntityBoat);
		GameRuleValues.waitForAnswer(context, 60);
		boolean onClient = context.computeOnClient(client -> client.thePlayer.isInWater());
		boolean onServer = context.computeOnServer(server -> GameRuleValues.player(server).isInWater());
		double feet = context.computeOnServer(server -> GameRuleValues.player(server).getEntityBoundingBox().minY) - center.getY();
		LOGGER.info("In a boat with the feet {} blocks above the pool's floor, the water touches the player: {}, {} on the server", feet,
				onClient, onServer);
		check(feet < 1.8, "the feet of a player in a boat should be below the surface, were at " + feet);
		check(!onClient && !onServer, "the water around a boat should not touch the player in it, was " + onClient + " and " + onServer);
		context.runOnServer(server -> {
			EntityPlayerMP player = GameRuleValues.player(server);
			player.ridingEntity.setDead();
			player.mountEntity(null);
		});
		context.waitFor("the player to leave the boat", client -> client.thePlayer.ridingEntity == null);
		reset(context, Features.FLUID_BOX);
		course.stand(0.5, Course.GROUND, 0.5, EAST);
		course.clear(center.add(-3, 0, -3), center.add(3, 1, 3));
	}

	/** Holds jump on the floor of shallow and of deep fluid. */
	private static void checkJump(final ClientGameTestContext context, final Course course, final Block fluid) {
		for (int level : new int[] {SHALLOW, 0}) {
			course.fill(START.add(-1, 0, -1), START.add(1, 0, 1), level(fluid, level));
			double[] heights = new double[2];
			for (GameVersion version : Features.FLUID_JUMP.versions()) {
				Settings.choose(context, Features.FLUID_JUMP, version);
				course.stand(START.getX() + 0.5, Course.GROUND, START.getZ() + 0.5, EAST);
				double highest = highest(context, course, settings -> settings.keyBindJump);
				heights[version == GameVersion.V26_4_1 ? 1 : 0] = highest;
				LOGGER.info("Holding jump in {} of the level {} got the player {} blocks up in {}", fluid.getUnlocalizedName(), level, highest,
						version.id());
			}
			if (level == SHALLOW) {
				boolean water = fluid == Blocks.water;
				check(Math.abs(heights[0] - (water ? 0.712 : 0.605)) < 0.001
						&& Math.abs(heights[1] - (water ? 1.340 : 0.760)) < 0.001, "in shallow " + fluid.getUnlocalizedName()
						+ ", the player should swim in 1.8.9 and jump in 26.4.1, but got up by " + heights[0] + " and " + heights[1]);
			} else {
				check(heights[0] == heights[1], "in deep " + fluid.getUnlocalizedName()
						+ ", the player should swim up the same way, but got up by " + heights[0] + " and " + heights[1]);
			}
		}
		reset(context, Features.FLUID_JUMP);
		course.clear(START.add(-1, 0, -1), START.add(1, 0, 1));
	}

	/**
	 * Walks into a wall from a slab beside fluid, without and with holding jump. Only from up there is the player out of the fluid 0.6
	 * blocks higher.
	 */
	private static void checkLedge(final ClientGameTestContext context, final Course course, final Block fluid) {
		double z = START.getZ() + 1.0 + WIDE_OVERLAP - HALF_WIDTH;
		course.fill(START.west(), START, Blocks.stone_slab.getDefaultState());
		course.fill(START.add(-1, 0, 1), START.south(), level(fluid, 0));
		course.fill(START.east(), START.add(1, 1, 1), STONE);
		for (GameVersion version : Features.FLUID_LEDGE.versions()) {
			boolean newer = version == GameVersion.V26_4_1;
			Settings.choose(context, Features.FLUID_LEDGE, version);
			course.stand(START.getX() + 0.5, Course.GROUND + SLAB, z, EAST);
			double walking = highest(context, course, settings -> settings.keyBindForward);
			course.stand(START.getX() + 0.5, Course.GROUND + SLAB, z, EAST);
			context.holdKey(settings -> settings.keyBindJump);
			double jumping = highest(context, course, settings -> settings.keyBindForward);
			context.releaseKey(settings -> settings.keyBindJump);
			LOGGER.info("At a wall in {}, the player got {} blocks up in {}, and {} while holding jump", fluid.getUnlocalizedName(), walking,
					version.id(), jumping);
			check(newer ? walking < 0.01 : walking > 1.0, "a wall in " + fluid.getUnlocalizedName() + " should only lift the player in 1.8.9, but "
					+ "got them " + walking + " blocks up in " + version.id());
			check(jumping > 1.0, "a wall in " + fluid.getUnlocalizedName() + " should lift a player who holds jump, but got them " + jumping
					+ " blocks up in " + version.id());
		}
		reset(context, Features.FLUID_LEDGE);
		course.stand(0.5, Course.GROUND, 0.5, EAST);
		course.clear(START.add(-1, 0, -1), START.add(1, 1, 1));
	}

	/** Lets the player fall by 0.2 blocks per tick in lava that reaches 0.34 blocks above the feet, and in deeper lava. */
	private static void checkLavaDrag(final ClientGameTestContext context, final Course course) {
		course.fill(START.add(-1, 0, -1), START.add(1, 0, 1), level(Blocks.lava, 0));
		for (GameVersion version : Features.LAVA_MOVEMENT.versions()) {
			Settings.choose(context, Features.LAVA_MOVEMENT, version);
			for (double height : new double[] {0.55, 0.3}) {
				course.hover(START.getX() + 0.5, START.getY() + height, START.getZ() + 0.5, EAST);
				course.drop();
				course.move(0.2, -0.2, 0.0);
				double falling = course.speed().yCoord;
				double sideways = course.speed().xCoord;
				LOGGER.info("In lava with the feet at {} in {}, a speed of 0.2 became {} sideways and {} down", height, version.id(), sideways,
						falling);
				// Half of it, or 0.8 of it and a sixteenth of the gravity, and then a quarter of the gravity.
				double expected = version == GameVersion.V26_4_1 && height > 0.5 ? -0.2 * 0.8 - 0.005 - 0.02 : -0.2 * 0.5 - 0.02;
				checkNear("falling in lava with the feet at " + height + " in " + version.id(), falling, expected);
				checkNear("moving sideways in lava with the feet at " + height + " in " + version.id(), sideways, 0.1);
			}
		}
		reset(context, Features.LAVA_MOVEMENT);
		course.stand(0.5, Course.GROUND, 0.5, EAST);
		course.clear(START.add(-1, 0, -1), START.add(1, 0, 1));
	}

	/** Holds a key for a second and returns how high the player got from where they were. */
	private static double highest(final ClientGameTestContext context, final Course course, final Function<GameSettings, KeyBinding> key) {
		double start = course.position().yCoord;
		double highest = 0.0;
		context.holdKey(key);
		for (int tick = 0; tick < WATCHED_TICKS; tick++) {
			context.waitTick();
			highest = Math.max(highest, course.position().yCoord - start);
		}
		context.releaseKey(key);
		return highest;
	}

	private static IBlockState level(final Block fluid, final int level) {
		return fluid.getStateFromMeta(level);
	}

	private static void checkNear(final String what, final double value, final double expected) {
		check(Math.abs(value - expected) < 1.0E-4, what + " should be " + expected + ", was " + value);
	}

	private static void reset(final ClientGameTestContext context, final Feature... features) {
		for (Feature feature : features) {
			Settings.choose(context, feature, GameVersion.VANILLA);
		}
	}
}
