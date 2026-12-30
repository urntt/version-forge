package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.PlayerPose;
import com.urntt.version.movement.PosedPlayer;
import java.util.Arrays;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldSettings;

/** Measures the player's pose, box, and eyes while sneaking, swimming, and crawling, on both sides, and how they move then. */
final class VersionPoseGameTest implements ClientGameTest {
	private static final float EAST = -90.0F;
	private static final int SETTLE_TICKS = 5;
	/** How far above the feet there has to be water for a swimming player to rise further. */
	private static final double SURFACE_HEIGHT = 0.9;
	private static final IBlockState STONE = Blocks.stone.getDefaultState();
	private static final IBlockState WATER = Blocks.water.getDefaultState();
	/** A slab in the upper half of its block. */
	private static final IBlockState TOP_SLAB = Blocks.stone_slab.getStateFromMeta(8);
	private static final BlockPos START = new BlockPos(-10, Course.GROUND, 0);
	private static final int LENGTH = 14;
	/** The pool's lowest water and how deep it is, which leaves its floor above the world's bedrock. */
	private static final int POOL = Course.GROUND - 2;
	private static final int DEPTH = 5;
	private static final int SURFACE = POOL + DEPTH;
	/** Beside the pool. */
	private static final double ASIDE = -3.5;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		checkSneaking(context, course);
		checkLowCeiling(context, course);
		checkTunnel(context, course);
		checkSwimming(context, course);
		checkSwimmingUp(context, course);
		checkSwimmingSprint(context, course);
		checkFlying(context, course);
		checkSprintingIntoWater(context, course);
		context.leaveWorld();
	}

	/** Sneaks on open ground. */
	private static void checkSneaking(final ClientGameTestContext context, final Course course) {
		for (GameVersion eyes : Features.SNEAK_EYE.versions()) {
			for (GameVersion box : Features.SNEAK_BOX.versions()) {
				Settings.choose(context, Features.SNEAK_EYE, eyes);
				Settings.choose(context, Features.SNEAK_BOX, box);
				course.stand(0.5, Course.GROUND, 0.5, EAST);
				checkShape(context, "standing", PlayerPose.STANDING, 1.8, 1.62, 1.62);
				context.holdKey(settings -> settings.keyBindSneak);
				context.waitTicks(SETTLE_TICKS);
				double height = box == GameVersion.V26_4_1 ? 1.5 : 1.8;
				double lowered = eyes == GameVersion.V26_4_1 ? 1.27 : 1.54;
				checkShape(context, "sneaking with the eyes of " + eyes.id() + " and the box of " + box.id(), PlayerPose.CROUCHING, height, lowered,
						eyes == GameVersion.V1_7_10 ? 1.62 : lowered);
				context.releaseKey(settings -> settings.keyBindSneak);
				context.waitTicks(SETTLE_TICKS);
			}
		}
		reset(context);
	}

	/** Sneaks under slabs 1.5 blocks above the ground, and stops sneaking there, with half of a block on the ground too. */
	private static void checkLowCeiling(final ClientGameTestContext context, final Course course) {
		course.fill(START.add(2, 1, -1), START.add(LENGTH, 1, 1), TOP_SLAB);
		for (GameVersion eyes : Features.SNEAK_EYE.versions()) {
			for (GameVersion box : Features.SNEAK_BOX.versions()) {
				boolean fits = box == GameVersion.V26_4_1;
				Settings.choose(context, Features.SNEAK_EYE, eyes);
				Settings.choose(context, Features.SNEAK_BOX, box);
				course.stand(START.getX() + 1.0, Course.GROUND, START.getZ() + 0.5, EAST);
				context.holdKey(settings -> settings.keyBindSneak);
				context.holdKey(settings -> settings.keyBindForward);
				context.waitTicks(40);
				double under = context.computeOnClient(client -> client.thePlayer.getEntityBoundingBox().maxX) - (START.getX() + 2);
				LOGGER.info("Sneaking under slabs with the box of {} got the player {} blocks under them", box.id(), under);
				check(fits ? under > 1.5 : under < 1.0E-6, "a player with the box of " + box.id() + " should " + (fits ? "" : "not ")
						+ "fit under slabs, but got " + under + " blocks under them");
				context.releaseKey(settings -> settings.keyBindSneak);
				context.waitTicks(SETTLE_TICKS);
				float input = forwardInput(context);
				context.releaseKey(settings -> settings.keyBindForward);
				LOGGER.info("After letting go of sneaking, {} of the forward input was left", input);
				check(Math.abs(input - (fits ? 0.3 : 1.0)) < 1.0E-6, "a player with the box of " + box.id() + " should " + (fits ? "stay slow" : "walk")
						+ " after letting go of sneaking at the slabs, but had an input of " + input);
				if (fits) {
					double lowered = eyes == GameVersion.V26_4_1 ? 1.27 : 1.54;
					checkShape(context, "under slabs without the sneak key with the eyes of " + eyes.id(), PlayerPose.CROUCHING, 1.5, lowered,
							eyes == GameVersion.V1_7_10 ? 1.62 : lowered);
				}
			}
		}

		// From a slab, 1.5 blocks below a whole block: nothing pushes a player out who fits there.
		Settings.choose(context, Features.SNEAK_BOX, GameVersion.V26_4_1);
		course.stand(0.5, Course.GROUND, 0.5, EAST);
		course.fill(START.add(2, 0, 0), START.add(LENGTH, 0, 0), Blocks.stone_slab.getDefaultState());
		course.fill(START.add(2, 1, -1), START.add(LENGTH, 1, 1), Blocks.air.getDefaultState());
		context.holdKey(settings -> settings.keyBindSneak);
		context.waitTicks(SETTLE_TICKS);
		course.put(START.getX() + 5.9, Course.GROUND + 0.5, START.getZ() + 0.5, EAST);
		course.fill(START.add(2, 2, -1), START.add(5, 2, 1), STONE);
		context.waitTicks(SETTLE_TICKS);
		Vec3 position = course.position();
		LOGGER.info("Between a slab and a block, the player stayed at {}", position);
		check(Math.abs(position.xCoord - (START.getX() + 5.9)) < 1.0E-6, "a crouching player should not be pushed out of a gap they fit into, but got to "
				+ position);
		context.releaseKey(settings -> settings.keyBindSneak);
		reset(context);
		course.stand(0.5, Course.GROUND, 0.5, EAST);
		course.clear(START.add(2, 0, -1), START.add(LENGTH, 2, 1));
	}

	/** Puts the player into a tunnel one block high and lets them move along it. */
	private static void checkTunnel(final ClientGameTestContext context, final Course course) {
		course.fill(START.add(0, 0, -1), START.add(LENGTH, 1, 1), STONE);
		course.fill(START.add(1, 0, 0), START.add(LENGTH, 0, 0), Blocks.air.getDefaultState());
		for (GameVersion version : Features.POSES.versions()) {
			for (GameVersion slowdown : Features.SNEAK_SLOWDOWN.versions()) {
				boolean crawls = version == GameVersion.V26_4_1;
				Settings.choose(context, Features.POSES, version);
				Settings.choose(context, Features.SNEAK_SLOWDOWN, slowdown);
				course.put(START.getX() + 3.5, Course.GROUND, START.getZ() + 0.5, EAST);
				context.waitTicks(SETTLE_TICKS);
				if (crawls) {
					checkShape(context, "in a tunnel in " + version.id(), PlayerPose.SWIMMING, 0.6, 0.4, 0.4);
				} else {
					checkShape(context, "in a tunnel in " + version.id(), PlayerPose.STANDING, 1.8, 1.62, 1.62);
				}
				double before = course.position().xCoord;
				context.holdKey(settings -> settings.keyBindForward);
				context.waitTicks(20);
				float input = forwardInput(context);
				double crawled = course.position().xCoord - before;
				context.releaseKey(settings -> settings.keyBindForward);
				LOGGER.info("In a tunnel in {} with the slowdown of {}, the player moved {} blocks in a second with an input of {}", version.id(),
						slowdown.id(), crawled, input);
				if (crawls) {
					check(crawled > 1.0 && crawled < 1.4 && Math.abs(input - 0.3) < 1.0E-6, "a player should crawl as fast as they sneak, but moved "
							+ crawled + " blocks in a second with an input of " + input);
					course.checkServerAgrees("in a tunnel");
				}
				// 1.8.9's player is stuck in the blocks.
				course.stand(0.5, Course.GROUND, 0.5, EAST);
			}
		}
		reset(context);
		Settings.choose(context, Features.SNEAK_SLOWDOWN, GameVersion.VANILLA);
		course.clear(START.add(0, 0, -1), START.add(LENGTH, 1, 1));
	}

	/** Sprints under water, and looks up and down while doing so. */
	private static void checkSwimming(final ClientGameTestContext context, final Course course) {
		pool(course);
		for (GameVersion version : Features.POSES.versions()) {
			boolean swims = version == GameVersion.V26_4_1;
			Settings.choose(context, Features.POSES, version);
			double[] speeds = new double[3];
			float[] pitches = {-60.0F, 0.0F, 60.0F};
			for (int i = 0; i < pitches.length; i++) {
				startSwimming(context, course, pitches[i], 2.0);
				speeds[i] = course.speed().yCoord;
				if (i == 1) {
					String situation = "sprinting under water in " + version.id();
					if (swims) {
						checkShape(context, situation, PlayerPose.SWIMMING, 0.6, 0.4, 0.4);
					} else {
						checkShape(context, situation, PlayerPose.STANDING, 1.8, 1.62, 1.62);
					}
					boolean onServer = context.computeOnServer(server -> ((PosedPlayer) GameRuleValues.player(server)).version$isSwimming());
					check(onServer == swims, "the server should " + (swims ? "" : "not ") + "take the player for swimming in " + version.id());
				}
				stop(context);
			}
			LOGGER.info("Sprinting under water in {}, the player moved up by {}", version.id(), Arrays.toString(speeds));
			if (swims) {
				// Where the pull towards the look, a drag of 0.8, and sinking by 0.02 come to rest.
				check(speeds[0] > 0.05 && speeds[2] < -0.2 && speeds[1] < 0.0 && speeds[1] > -0.1,
						"a swimming player should follow their look, but moved up by " + Arrays.toString(speeds));
			} else {
				check(speeds[0] == speeds[1] && speeds[1] == speeds[2], "a standing player should not follow their look, but moved up by "
						+ Arrays.toString(speeds));
			}
		}
		reset(context);
	}

	/** Swims upward out of the water, which only gets there while holding jump. */
	private static void checkSwimmingUp(final ClientGameTestContext context, final Course course) {
		Settings.choose(context, Features.POSES, GameVersion.V26_4_1);
		Settings.choose(context, Features.WATER_SINKING, GameVersion.V26_4_1);
		double[] highest = {-DEPTH, -DEPTH};
		for (int jump = 0; jump < 2; jump++) {
			startSwimming(context, course, -80.0F, 2.0);
			if (jump == 1) {
				context.holdKey(settings -> settings.keyBindJump);
			}
			for (int tick = 0; tick < 40; tick++) {
				context.waitTick();
				highest[jump] = Math.max(highest[jump], course.position().yCoord - SURFACE);
			}
			context.releaseKey(settings -> settings.keyBindJump);
			stop(context);
		}
		LOGGER.info("Swimming up got the player to {} blocks below the surface, and to {} while holding jump", -highest[0], -highest[1]);
		check(highest[0] < 0.0 && highest[0] > -SURFACE_HEIGHT, "looking up should get a swimming player close below the surface, but got them to " + highest[0]);
		check(highest[1] > highest[0] + 0.2, "holding jump should get a swimming player farther up, but got them to " + highest[1]);
		Settings.choose(context, Features.WATER_SINKING, GameVersion.VANILLA);
		reset(context);
	}

	/** Keeps swimming against a wall and while sneaking, stops without any key, and starts while sneaking. */
	private static void checkSwimmingSprint(final ClientGameTestContext context, final Course course) {
		Settings.choose(context, Features.POSES, GameVersion.V26_4_1);
		startSwimming(context, course, 0.0F, LENGTH - 1.0);
		context.waitFor("the player to swim into the wall", client -> client.thePlayer.isCollidedHorizontally);
		context.waitTicks(SETTLE_TICKS);
		check(isSwimming(context), "a wall should not stop a swimming player");

		context.holdKey(settings -> settings.keyBindSneak);
		context.waitTicks(SETTLE_TICKS);
		check(isSwimming(context), "sneaking should not stop a swimming player");
		context.releaseKey(settings -> settings.keyBindForward);
		context.waitTicks(SETTLE_TICKS);
		check(isSwimming(context), "a player should swim on while holding sneak");
		context.releaseKey(settings -> settings.keyBindSneak);
		context.waitTicks(SETTLE_TICKS);
		check(!isSwimming(context) && !context.computeOnClient(client -> client.thePlayer.isSprinting()),
				"a player should stop swimming without any key");

		// Before the player swims, the slowdown of sneaking stops every sprint in 1.8.9.
		Settings.choose(context, Features.SPRINT_SLOW_INPUT, GameVersion.V26_4_1);
		context.holdKey(settings -> settings.keyBindSneak);
		context.waitTicks(SETTLE_TICKS);
		context.holdKey(settings -> settings.keyBindForward);
		context.holdKey(settings -> settings.keyBindSprint);
		context.waitTicks(SETTLE_TICKS);
		check(isSwimming(context), "a sneaking player should be able to start swimming");
		context.releaseKey(settings -> settings.keyBindSneak);
		stop(context);
		Settings.choose(context, Features.SPRINT_SLOW_INPUT, GameVersion.VANILLA);
		reset(context);
	}

	/** Presses jump twice while swimming and while standing in water, and sneaks while flying. */
	private static void checkFlying(final ClientGameTestContext context, final Course course) {
		context.runOnServer(server -> GameRuleValues.player(server).setGameType(WorldSettings.GameType.CREATIVE));
		context.waitFor("creative mode", client -> client.thePlayer.capabilities.allowFlying);
		for (GameVersion version : Features.POSES.versions()) {
			boolean swims = version == GameVersion.V26_4_1;
			Settings.choose(context, Features.POSES, version);
			startSwimming(context, course, 0.0F, 2.0);
			for (int press = 0; press < 2; press++) {
				context.holdKey(settings -> settings.keyBindJump);
				context.waitTick();
				context.releaseKey(settings -> settings.keyBindJump);
				context.waitTick();
			}
			boolean flies = context.computeOnClient(client -> client.thePlayer.capabilities.isFlying);
			check(flies != swims, "pressing jump twice under water should " + (swims ? "not " : "") + "start to fly in " + version.id());
			stop(context);
			course.drop();
			context.runOnClient(client -> client.thePlayer.sendPlayerAbilities());
		}

		course.stand(0.5, Course.GROUND, ASIDE, EAST);
		for (GameVersion version : new GameVersion[] {GameVersion.V1_8_9, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.SNEAK_EYE, version);
			Settings.choose(context, Features.SNEAK_BOX, version);
			course.hover(0.5, Course.GROUND + 10.0, ASIDE, EAST);
			context.runOnClient(client -> client.thePlayer.sendPlayerAbilities());
			context.holdKey(settings -> settings.keyBindSneak);
			context.waitTicks(3);
			double eyes = version == GameVersion.V26_4_1 ? 1.62 : 1.54;
			checkShape(context, "sneaking while flying in " + version.id(), PlayerPose.STANDING, 1.8, eyes, eyes);
			context.releaseKey(settings -> settings.keyBindSneak);
			context.waitTicks(SETTLE_TICKS);
			course.drop();
			context.runOnClient(client -> client.thePlayer.sendPlayerAbilities());
		}
		reset(context);
		context.runOnServer(server -> GameRuleValues.player(server).setGameType(WorldSettings.GameType.SURVIVAL));
		context.waitFor("survival mode", client -> !client.thePlayer.capabilities.allowFlying);
		course.stand(0.5, Course.GROUND, ASIDE, EAST);
		course.clear(START.add(-1, 0, -1), START.add(LENGTH, SURFACE - Course.GROUND, 1));
	}

	/**
	 * Runs off a cliff and jumps off it into deep water, with everything as in 26.4.1. The height, the sprint, and the start of
	 * swimming are those of 26.4.1 on the same course: a sprint ends at the surface, so only who holds the sprint key swims.
	 */
	private static void checkSprintingIntoWater(final ClientGameTestContext context, final Course course) {
		Settings.configure(context, config -> config.applyPreset(GameVersion.V26_4_1));
		for (boolean key : new boolean[] {true, false}) {
			for (boolean jump : new boolean[] {true, false}) {
				String way = (jump ? "jumping" : "running") + (key ? " with the sprint key" : " after pressing forward twice");
				int[] ticks = sprintIntoWater(context, course, key, jump);
				LOGGER.info("Into the water by {}: the sprint stops after {} ticks and starts again after {}, swimming after {}", way, ticks[0],
						ticks[1], ticks[2]);
				check(ticks[0] == (jump ? 12 : 6), "the water should end a sprint by " + way + " as soon as in 26.4.1, not after " + ticks[0] + " ticks");
				int again = !key ? 0 : jump ? 17 : 27;
				int swims = key ? again + 1 : 0;
				check(ticks[1] == again && ticks[2] == swims, "a player should sprint after " + again + " and swim after " + swims + " ticks by " + way
						+ ", but did so after " + ticks[1] + " and " + ticks[2]);
			}
		}
		Settings.configure(context, config -> config.applyPreset(GameVersion.VANILLA));
		reset(context);
	}

	/** After how many ticks the player stops sprinting, starts again, and swims, or 0 for never. */
	private static int[] sprintIntoWater(final ClientGameTestContext context, final Course course, final boolean key, final boolean jump) {
		BlockPos start = new BlockPos(-20, Course.GROUND, 0);
		course.stand(0.5, Course.GROUND, ASIDE, EAST);
		course.fill(start.add(-1, 0, -3), start.add(9, 6, 3), STONE);
		course.fill(start.add(10, 0, -3), start.add(30, 6, 3), Blocks.glass.getDefaultState());
		course.fill(start.add(10, 1, -2), start.add(29, 6, 2), WATER);
		course.put(start.getX() + 2.5, Course.GROUND + 7.0, 0.5, EAST);
		context.waitTicks(SETTLE_TICKS);
		context.holdKey(settings -> settings.keyBindForward);
		if (key) {
			context.holdKey(settings -> settings.keyBindSprint);
		} else {
			context.waitTick();
			context.releaseKey(settings -> settings.keyBindForward);
			context.waitTick();
			context.holdKey(settings -> settings.keyBindForward);
		}
		context.waitFor("the player at the edge", client -> client.thePlayer.posX > start.getX() + 9.4);
		if (jump) {
			context.holdKey(settings -> settings.keyBindJump);
			context.waitTick();
			context.releaseKey(settings -> settings.keyBindJump);
		}
		int[] ticks = new int[3];
		for (int tick = 1; tick <= 50; tick++) {
			context.waitTick();
			boolean[] now = context.computeOnClient(client -> new boolean[] {!client.thePlayer.isSprinting(), client.thePlayer.isSprinting(),
					((PosedPlayer) client.thePlayer).version$isSwimming()});
			now[1] &= ticks[0] > 0;
			for (int i = 0; i < ticks.length; i++) {
				ticks[i] = ticks[i] == 0 && now[i] ? tick : ticks[i];
			}
		}
		stop(context);
		return ticks;
	}

	/** Digs a pool of water with walls. */
	private static void pool(final Course course) {
		course.stand(0.5, Course.GROUND, ASIDE, EAST);
		course.fill(new BlockPos(START.getX() - 1, POOL - 1, -1), new BlockPos(START.getX() + LENGTH, SURFACE - 1, 1), STONE);
		course.fill(new BlockPos(START.getX(), POOL, 0), new BlockPos(START.getX() + LENGTH - 1, SURFACE - 1, 0), WATER);
	}

	/** Sprints for a second from the middle of the pool's depth, {@code x} blocks away from its west end. */
	private static void startSwimming(final ClientGameTestContext context, final Course course, final float pitch, final double x) {
		course.hover(START.getX() + x, POOL + 3.0, START.getZ() + 0.5, EAST);
		context.runOnClient(client -> client.thePlayer.rotationPitch = pitch);
		course.drop();
		context.holdKey(settings -> settings.keyBindForward);
		context.holdKey(settings -> settings.keyBindSprint);
		context.waitTicks(10);
	}

	private static void stop(final ClientGameTestContext context) {
		context.releaseKey(settings -> settings.keyBindSprint);
		context.releaseKey(settings -> settings.keyBindForward);
		context.runOnClient(client -> {
			client.thePlayer.setSprinting(false);
			client.thePlayer.rotationPitch = 0.0F;
		});
		context.waitTicks(SETTLE_TICKS);
	}

	private static boolean isSwimming(final ClientGameTestContext context) {
		return context.computeOnClient(client -> ((PosedPlayer) client.thePlayer).version$isSwimming());
	}

	/** How much of the forward input is left in the next tick, where 1 is walking. */
	private static float forwardInput(final ClientGameTestContext context) {
		context.waitTick();
		return context.computeOnClient(client -> client.thePlayer.movementInput.moveForward);
	}

	/** Checks the player's shape on both sides, where only the eyes can differ between them. */
	private static void checkShape(final ClientGameTestContext context, final String situation, final PlayerPose pose, final double height,
			final double eyes, final double eyesOnServer) {
		GameRuleValues.waitForServer(context, SETTLE_TICKS);
		String onClient = context.computeOnClient(client -> shape(client.thePlayer));
		String onServer = context.computeOnServer(server -> shape(GameRuleValues.player(server)));
		LOGGER.info("The player {}: {}, {} on the server", situation, onClient, onServer);
		check(onClient.equals(shape(pose, height, eyes)) && onServer.equals(shape(pose, height, eyesOnServer)), "the player " + situation
				+ " should be " + shape(pose, height, eyes) + " with the eyes at " + eyesOnServer + " on the server, was " + onClient + " and "
				+ onServer);
	}

	private static String shape(final EntityPlayer player) {
		check(player.width == 0.6F, "the player should be 0.6 blocks wide, was " + player.width);
		return shape(((PosedPlayer) player).version$pose(), player.getEntityBoundingBox().maxY - player.getEntityBoundingBox().minY,
				player.getEyeHeight());
	}

	private static String shape(final PlayerPose pose, final double height, final double eyes) {
		return String.format("%s %.3f high with eyes at %.3f", pose, height, eyes);
	}

	private static void reset(final ClientGameTestContext context) {
		Settings.choose(context, Features.SNEAK_EYE, GameVersion.VANILLA);
		Settings.choose(context, Features.SNEAK_BOX, GameVersion.VANILLA);
		Settings.choose(context, Features.POSES, GameVersion.VANILLA);
	}
}
