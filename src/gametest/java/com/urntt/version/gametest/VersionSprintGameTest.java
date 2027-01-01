package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.Collections;
import java.util.function.Function;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.world.WorldSettings;

/** Measures when the player starts and stops sprinting, when sneaking slows them, and how fast they fly while sprinting. */
final class VersionSprintGameTest implements ClientGameTest {
	private static final int WATCHED_TICKS = 8;
	/** A sprint into a wall goes on until the tick after the one in which the player hits it. */
	private static final int STOP_TICKS = 2;
	private static final int SETTLE_TICKS = 20;
	private static final int SPRINT_TICKS = 600;
	private static final float EAST = -90.0F;
	/** Facing east, but 5 degrees towards a wall in the south; 26.4.1 counts less than 8 as brushing it. */
	private static final float ALONG_WALL = -85.0F;
	private static final float INTO_WALL = -80.0F;
	private static final BlockPos START = new BlockPos(-10, Course.GROUND, 0);
	private static final int LENGTH = 20;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		checkWalls(context, course);
		checkSlowInput(context, course);
		checkBlindnessAndWater(context, course);
		checkDoubleTap(context, course);
		checkWindow(context, course);
		checkTimeLimit(context, course);
		checkSneakSlowdown(context, course);
		checkFlying(context, course);
		context.leaveWorld();
	}

	private static void checkWalls(final ClientGameTestContext context, final Course course) {
		course.fill(START.south(), START.add(LENGTH, 1, 1), Blocks.stone.getDefaultState());
		for (GameVersion version : Features.SPRINT_WALLS.versions()) {
			boolean newer = version == GameVersion.V26_4_1;
			Settings.choose(context, Features.SPRINT_WALLS, version);
			for (float yaw : new float[] {ALONG_WALL, INTO_WALL}) {
				course.stand(START.getX() + 0.5, Course.GROUND, START.getZ() + 0.69, yaw);
				startSprinting(context, 0);
				int ticks = countSprinting(context);
				stop(context);
				LOGGER.info("Sprinting along a wall at yaw {} in {} went on for {} ticks", yaw, version.id(), ticks);
				check(newer && yaw == ALONG_WALL ? ticks == WATCHED_TICKS : ticks <= STOP_TICKS, "a sprint into a wall at the yaw " + yaw
						+ " went on for " + ticks + " ticks in " + version.id());
			}
		}
		Settings.choose(context, Features.SPRINT_WALLS, GameVersion.VANILLA);
		course.clear(START, START.add(LENGTH, 1, 1));
	}

	/** Sneaks, and draws a bow, while sprinting. */
	private static void checkSlowInput(final ClientGameTestContext context, final Course course) {
		hold(context, new ItemStack(Items.bow), new ItemStack(Items.arrow, 64));
		for (GameVersion version : Features.SPRINT_SLOW_INPUT.versions()) {
			boolean newer = version == GameVersion.V26_4_1;
			Settings.choose(context, Features.SPRINT_SLOW_INPUT, version);
			checkSlowed(context, course, "sneaking", settings -> settings.keyBindSneak, newer);
			checkSlowed(context, course, "drawing a bow", settings -> settings.keyBindUseItem, newer);

			toStart(course);
			startSprinting(context, 3);
			context.releaseKey(settings -> settings.keyBindForward);
			context.waitTick();
			check(!isSprinting(context), "letting go of forward should stop a sprint in " + version.id());
			stop(context);
		}
		Settings.choose(context, Features.SPRINT_SLOW_INPUT, GameVersion.VANILLA);
		hold(context, null, null);
	}

	private static void checkSlowed(final ClientGameTestContext context, final Course course, final String what,
			final Function<GameSettings, KeyBinding> key, final boolean goesOn) {
		toStart(course);
		startSprinting(context, 3);
		context.holdKey(key);
		int ticks = countSprinting(context);
		boolean started = tryToStart(context);
		context.releaseKey(key);
		stop(context);
		LOGGER.info("The player sprinted for {} ticks while {}, and could start: {}", ticks, what, started);
		check(ticks == (goesOn ? WATCHED_TICKS : 0), "a sprint should " + (goesOn ? "go on" : "stop") + " while " + what + ", but lasted "
				+ ticks + " ticks");
		check(!started, "no sprint should start while " + what);
	}

	private static void checkBlindnessAndWater(final ClientGameTestContext context, final Course course) {
		Feature feature = Features.SPRINT_BLIND_WATER;
		context.runOnServer(server -> GameRuleValues.player(server).addPotionEffect(new PotionEffect(Potion.blindness.id, 100000)));
		context.waitFor("the blindness", client -> client.thePlayer.isPotionActive(Potion.blindness));
		for (GameVersion version : feature.versions()) {
			boolean newer = version == GameVersion.V26_4_1;
			Settings.choose(context, feature, version);
			toStart(course);
			startSprinting(context, 0);
			int ticks = countSprinting(context);
			boolean started = tryToStart(context);
			stop(context);
			LOGGER.info("The player sprinted for {} ticks while blind in {}, and could start: {}", ticks, version.id(), started);
			check(ticks == (newer ? 0 : WATCHED_TICKS), "blindness should " + (newer ? "" : "not ") + "stop a sprint in " + version.id());
			check(!started, "no sprint should start while blind in " + version.id());
		}
		context.runOnServer(server -> GameRuleValues.player(server).clearActivePotions());
		context.waitFor("the end of the blindness", client -> !client.thePlayer.isPotionActive(Potion.blindness));

		// A channel one block deep, and one of three blocks in which the player is under water.
		BlockPos low = START.add(0, -3, 0);
		for (int depth : new int[] {1, 3}) {
			course.fill(START.down(depth), START.add(LENGTH, -1, 0), Blocks.water.getDefaultState());
			for (GameVersion version : feature.versions()) {
				boolean stops = version == GameVersion.V26_4_1 && depth == 1;
				Settings.choose(context, feature, version);
				course.stand(START.getX() + 1.5, Course.GROUND - depth, START.getZ() + 0.5, EAST);
				check(context.computeOnClient(client -> client.thePlayer.isInWater()), "the player should be in the water");
				startSprinting(context, 0);
				int ticks = countSprinting(context);
				boolean started = tryToStart(context);
				stop(context);
				LOGGER.info("The player sprinted for {} ticks in water {} deep in {}, and could start: {}", ticks, depth, version.id(), started);
				check(ticks == (stops ? 0 : WATCHED_TICKS), "water " + depth + " deep should " + (stops ? "" : "not ") + "stop a sprint in "
						+ version.id() + ", which lasted " + ticks + " ticks");
				check(started != stops, "a sprint should " + (stops ? "not " : "") + "start in water " + depth + " deep in " + version.id());

				course.stand(START.getX() + 1.5, Course.GROUND - depth, START.getZ() + 0.5, EAST);
				tap(context, settings -> settings.keyBindForward);
				context.runOnClient(client -> client.thePlayer.setPosition(START.getX() + 1.5, Course.GROUND, START.getZ() - 1.5));
				check(isStartedByForward(context) != stops, "a first tap in water " + depth + " deep should " + (stops ? "not " : "")
						+ "count in " + version.id());
				stop(context);
			}
			// Beside the channel, so that filling it with ground does not bury the player.
			course.stand(START.getX() + 0.5, Course.GROUND, START.getZ() - 1.5, EAST);
		}
		Settings.choose(context, feature, GameVersion.VANILLA);
		course.clear(low, START.add(LENGTH, 0, 0));
	}

	private static void checkDoubleTap(final ClientGameTestContext context, final Course course) {
		for (GameVersion slowdown : Features.SNEAK_SLOWDOWN.versions()) {
			Settings.choose(context, Features.SNEAK_SLOWDOWN, slowdown);
			for (GameVersion version : Features.SPRINT_START.versions()) {
				Settings.choose(context, Features.SPRINT_START, version);
				boolean newer = version == GameVersion.V26_4_1;
				String situation = " in " + version.id() + " with the slowdown of " + slowdown.id();

				toStart(course);
				tap(context, settings -> settings.keyBindForward);
				check(isStartedByForward(context), "a double tap should start a sprint" + situation);
				stop(context);
				toStart(course);
				tap(context, settings -> settings.keyBindForward);
				context.waitTicks(7);
				check(!isStartedByForward(context), "two taps that are too far apart should not start a sprint" + situation);
				stop(context);

				toStart(course);
				tap(context, settings -> settings.keyBindJump);
				tap(context, settings -> settings.keyBindForward);
				boolean inAir = isStartedByForward(context) && !context.computeOnClient(client -> client.thePlayer.onGround);
				stop(context);
				check(inAir == newer, "a double tap in the air should " + (newer ? "" : "not ") + "start a sprint" + situation);

				toStart(course);
				tap(context, settings -> settings.keyBindForward);
				tap(context, settings -> settings.keyBindBack);
				boolean acrossBackward = isStartedByForward(context);
				stop(context);
				check(acrossBackward != newer, "walking backward should " + (newer ? "" : "not ") + "cancel a tap" + situation);

				toStart(course);
				tap(context, settings -> settings.keyBindForward);
				tap(context, settings -> settings.keyBindSneak);
				// Not in the tick right after sneaking, in which 1.8.9 takes no press.
				context.waitTick();
				boolean acrossSneaking = isStartedByForward(context);
				stop(context);
				check(acrossSneaking != newer, "sneaking should " + (newer ? "" : "not ") + "cancel a tap" + situation);

				// Letting go of sneaking twice with forward held; the first press of forward is too old by then.
				toStart(course);
				context.holdKey(settings -> settings.keyBindForward);
				context.waitTicks(10);
				tap(context, settings -> settings.keyBindSneak);
				boolean releasingSneak = isStartedByReleasingSneak(context);
				stop(context);
				check(releasingSneak == (version == GameVersion.V1_7_10), "letting go of sneaking twice should "
						+ (version == GameVersion.V1_7_10 ? "" : "not ") + "start a sprint" + situation);

				// Letting go of a drawn bow with forward held raises the input like a press.
				hold(context, new ItemStack(Items.bow), new ItemStack(Items.arrow, 64));
				toStart(course);
				context.holdKey(settings -> settings.keyBindForward);
				context.holdKey(settings -> settings.keyBindUseItem);
				context.waitTicks(10);
				context.releaseKey(settings -> settings.keyBindUseItem);
				context.waitTicks(2);
				context.releaseKey(settings -> settings.keyBindForward);
				context.waitTick();
				boolean afterItem = isStartedByForward(context);
				stop(context);
				hold(context, null, null);
				check(afterItem != newer, "letting go of a bow should " + (newer ? "not " : "") + "count as a tap" + situation);
				LOGGER.info("Double taps{}: in the air {}, across backward {}, across sneaking {}, letting go of sneaking {}, after a bow {}",
						situation, inAir, acrossBackward, acrossSneaking, releasingSneak, afterItem);
			}
		}
		Settings.choose(context, Features.SPRINT_START, GameVersion.VANILLA);
		Settings.choose(context, Features.SNEAK_SLOWDOWN, GameVersion.VANILLA);
	}

	/** The second tap has to come within the ticks of the option, which leaves the double tap that starts flying alone. */
	private static void checkWindow(final ClientGameTestContext context, final Course course) {
		for (int window : new int[] {0, 3, NewerOption.SPRINT_WINDOW.defaultValue(), 10}) {
			Settings.configure(context, config -> config.setOption(NewerOption.SPRINT_WINDOW, window));
			// Which taps count is another matter, so once is enough for the other versions.
			for (GameVersion version : window == 10 ? Features.SPRINT_START.versions() : Collections.singletonList(GameVersion.VANILLA)) {
				Settings.choose(context, Features.SPRINT_START, version);
				int last = 0;
				// The second press comes at least two ticks after the first one.
				for (int ticks = Math.max(2, window - 1); ticks <= Math.max(2, window); ticks++) {
					toStart(course);
					tap(context, settings -> settings.keyBindForward);
					context.waitTicks(ticks - 2);
					if (isStartedByForward(context)) {
						last = ticks;
					}
					stop(context);
				}
				LOGGER.info("With a window of {} ticks, a second tap starts a sprint up to {} ticks later in {}", window, last, version.id());
				check(last == Math.max(0, window - 1), "with a window of " + window + " ticks, a tap " + last + " ticks after the first one started a"
						+ " sprint in " + version.id());
			}
			toStart(course);
			context.runOnClient(client -> client.thePlayer.capabilities.allowFlying = true);
			tap(context, settings -> settings.keyBindJump);
			context.waitTicks(3);
			tap(context, settings -> settings.keyBindJump);
			boolean flies = context.computeOnClient(client -> {
				boolean flying = client.thePlayer.capabilities.isFlying;
				client.thePlayer.capabilities.isFlying = false;
				client.thePlayer.capabilities.allowFlying = false;
				return flying;
			});
			check(flies, "two jumps five ticks apart should start flying, also with a window of " + window + " ticks for sprinting");
			context.waitTicks(SETTLE_TICKS);
		}
		Settings.choose(context, Features.SPRINT_START, GameVersion.VANILLA);
		Settings.configure(context, config -> config.setOption(NewerOption.SPRINT_WINDOW, NewerOption.SPRINT_WINDOW.defaultValue()));
	}

	/** Lets the player run in a circle, on ground they do not tire of. */
	private static void checkTimeLimit(final ClientGameTestContext context, final Course course) {
		context.runOnServer(server -> GameRuleValues.player(server).setGameType(WorldSettings.GameType.CREATIVE));
		for (GameVersion version : Features.SPRINT_LIMIT.versions()) {
			boolean newer = version == GameVersion.V26_4_1;
			Settings.choose(context, Features.SPRINT_LIMIT, version);
			toStart(course);
			startSprinting(context, 0);
			int ticks = 0;
			while (ticks <= SPRINT_TICKS + 10 && isSprinting(context)) {
				context.runOnClient(client -> client.thePlayer.rotationYaw += 6.0F);
				context.waitTick();
				ticks++;
			}
			stop(context);
			LOGGER.info("A sprint lasted {} ticks in {}", ticks, version.id());
			check(newer ? ticks > SPRINT_TICKS + 10 : ticks == SPRINT_TICKS, "a sprint should " + (newer ? "go on" : "last 600 ticks")
					+ " in " + version.id() + ", but lasted " + ticks);
		}
		Settings.choose(context, Features.SPRINT_LIMIT, GameVersion.VANILLA);
		context.runOnServer(server -> GameRuleValues.player(server).setGameType(WorldSettings.GameType.SURVIVAL));
		context.waitFor("survival mode", client -> !client.thePlayer.capabilities.isCreativeMode);
	}

	/** The forward input in the ticks after the sneak key goes down and after it comes up again, on the ground and while flying. */
	private static void checkSneakSlowdown(final ClientGameTestContext context, final Course course) {
		for (GameVersion version : Features.SNEAK_SLOWDOWN.versions()) {
			boolean newer = version == GameVersion.V26_4_1;
			Settings.choose(context, Features.SNEAK_SLOWDOWN, version);
			toStart(course);
			context.holdKey(settings -> settings.keyBindForward);
			context.waitTick();
			String inputs = inputs(context, 2, true) + " | " + inputs(context, 2, false);
			String expected = newer ? "1.0 0.3 | 0.3 1.0" : "0.3 0.3 | 1.0 1.0";
			context.runOnClient(client -> {
				client.thePlayer.capabilities.allowFlying = true;
				client.thePlayer.capabilities.isFlying = true;
				client.thePlayer.setPosition(client.thePlayer.posX, client.thePlayer.posY + 5.0, client.thePlayer.posZ);
			});
			String flying = inputs(context, 2, true);
			inputs(context, 1, false);
			context.runOnClient(client -> {
				client.thePlayer.capabilities.isFlying = false;
				client.thePlayer.capabilities.allowFlying = false;
			});
			stop(context);
			LOGGER.info("The forward input around sneaking in {}: {}, and while flying {}", version.id(), inputs, flying);
			check(inputs.equals(expected), "the forward input around sneaking should be " + expected + " in " + version.id() + ", was " + inputs);
			check(flying.equals(newer ? "1.0 1.0" : "0.3 0.3"), "the forward input of a flying, sneaking player in " + version.id() + " was " + flying);
		}
		Settings.choose(context, Features.SNEAK_SLOWDOWN, GameVersion.VANILLA);
	}

	private static String inputs(final ClientGameTestContext context, final int ticks, final boolean sneaking) {
		if (sneaking) {
			context.holdKey(settings -> settings.keyBindSneak);
		} else {
			context.releaseKey(settings -> settings.keyBindSneak);
		}
		StringBuilder inputs = new StringBuilder();
		for (int tick = 0; tick < ticks; tick++) {
			context.waitTick();
			float forward = context.computeOnClient(client -> client.thePlayer.movementInput.moveForward);
			inputs.append(tick == 0 ? "" : " ").append(String.format("%.1f", forward));
		}
		return inputs.toString();
	}

	private static void checkFlying(final ClientGameTestContext context, final Course course) {
		context.runOnServer(server -> GameRuleValues.player(server).setGameType(WorldSettings.GameType.CREATIVE));
		context.waitFor("creative mode", client -> client.thePlayer.capabilities.allowFlying);
		for (GameVersion version : Features.FLY_SPRINT.versions()) {
			Settings.choose(context, Features.FLY_SPRINT, version);
			toStart(course);
			context.runOnClient(client -> {
				client.thePlayer.setPosition(client.thePlayer.posX, client.thePlayer.posY + 5.0, client.thePlayer.posZ);
				client.thePlayer.capabilities.isFlying = true;
				client.thePlayer.sendPlayerAbilities();
			});
			startSprinting(context, 40);
			double speed = context.computeOnClient(client -> client.thePlayer.isSprinting() && client.thePlayer.capabilities.isFlying
					? client.thePlayer.posX - client.thePlayer.prevPosX : 0.0);
			stop(context);
			context.runOnClient(client -> {
				client.thePlayer.capabilities.isFlying = false;
				client.thePlayer.sendPlayerAbilities();
			});
			LOGGER.info("Sprinting while flying in {} moved the player {} blocks per tick", version.id(), speed);
			double expected = version == GameVersion.V1_7_10 ? 0.532 : 1.064;
			check(Math.abs(speed - expected) < 0.01, "the player should fly " + expected + " blocks per tick in " + version.id() + ", was " + speed);
		}
		Settings.choose(context, Features.FLY_SPRINT, GameVersion.VANILLA);
		context.runOnServer(server -> GameRuleValues.player(server).setGameType(WorldSettings.GameType.SURVIVAL));
		toStart(course);
	}

	private static void toStart(final Course course) {
		course.stand(START.getX() + 0.5, Course.GROUND, START.getZ() + 0.5, EAST);
	}

	/** Holds forward and makes the player sprint, whatever may start a sprint. */
	private static void startSprinting(final ClientGameTestContext context, final int ticks) {
		context.holdKey(settings -> settings.keyBindForward);
		context.runOnClient(client -> client.thePlayer.setSprinting(true));
		context.waitTicks(ticks);
	}

	private static int countSprinting(final ClientGameTestContext context) {
		int ticks = 0;
		for (int tick = 0; tick < WATCHED_TICKS; tick++) {
			context.waitTick();
			if (isSprinting(context)) {
				ticks++;
			}
		}
		return ticks;
	}

	/** Stops a sprint and holds the sprint key, with forward held, for a few ticks; returns whether another one started. */
	private static boolean tryToStart(final ClientGameTestContext context) {
		context.runOnClient(client -> client.thePlayer.setSprinting(false));
		context.holdKey(settings -> settings.keyBindForward);
		context.holdKey(settings -> settings.keyBindSprint);
		context.waitTicks(3);
		boolean started = isSprinting(context);
		context.releaseKey(settings -> settings.keyBindSprint);
		return started;
	}

	/** Holds a key for one tick and lets go of it for one. */
	private static void tap(final ClientGameTestContext context, final Function<GameSettings, KeyBinding> key) {
		context.holdKey(key);
		context.waitTick();
		context.releaseKey(key);
		context.waitTick();
	}

	private static boolean isStartedByForward(final ClientGameTestContext context) {
		context.holdKey(settings -> settings.keyBindForward);
		context.waitTick();
		return isSprinting(context);
	}

	/**
	 * Looks after each of two ticks. The server tells the player that they no longer sneak with all that it knows of them, so
	 * if its message comes right after the sprint has started, it ends it, as in vanilla.
	 */
	private static boolean isStartedByReleasingSneak(final ClientGameTestContext context) {
		tap(context, settings -> settings.keyBindSneak);
		boolean isStarted = isSprinting(context);
		context.waitTick();
		return isStarted || isSprinting(context);
	}

	private static void stop(final ClientGameTestContext context) {
		context.releaseKey(settings -> settings.keyBindForward);
		context.runOnClient(client -> client.thePlayer.setSprinting(false));
		context.waitTicks(SETTLE_TICKS);
	}

	private static boolean isSprinting(final ClientGameTestContext context) {
		return context.computeOnClient(client -> client.thePlayer.isSprinting());
	}

	/** Puts the item into the player's hand and the other one next to it, or empties both. */
	private static void hold(final ClientGameTestContext context, final ItemStack item, final ItemStack other) {
		context.runOnServer(server -> {
			EntityPlayerMP player = GameRuleValues.player(server);
			player.inventory.currentItem = 0;
			player.inventory.mainInventory[0] = item;
			player.inventory.mainInventory[1] = other;
			player.inventoryContainer.detectAndSendChanges();
		});
		context.runOnClient(client -> client.thePlayer.inventory.currentItem = 0);
		context.waitFor("the item", client -> ItemStack.areItemStacksEqual(client.thePlayer.getHeldItem(), item));
	}
}
