package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldSettings.GameType;

/**
 * Measures what the client aims at and how far it reaches, what a click that hits nothing leaves behind, and how the client
 * moves a mob that was hit. The targets only exist on the client, so nothing but the test moves them.
 */
final class VersionAimGameTest implements ClientGameTest {
	private static final float SOUTH = 0.0F;
	private static final float NORTH = 180.0F;
	private static final double X = 0.5;
	private static final int TARGET_ID = 4713;
	/** How much a step of the search for the reach moves the target. */
	private static final double STEP = 1.0 / 64.0;
	private static final double FARTHEST = 7.0;
	/** Below the eyes, so that they look at the middle of a pig, which is 0.9 blocks wide and high. */
	private static final double PIG_BELOW_EYES = 0.45;
	private static final double PIG_RADIUS = 0.45;
	private static final double SURVIVAL_REACH = 3.0;
	private static final double CREATIVE_REACH = 5.0;
	private static final double MARGIN = 0.1;
	/** How much of a block the player has mined. Vanilla does not call it hitting when they go on with the block they mined last. */
	private static final Field MINED = GameRuleValues.field(PlayerControllerMP.class, "curBlockDamageMP");
	/** Longer than the 10 ticks for which a miss blocks the attack key. */
	private static final int WATCHED_TICKS = 20;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		checkMargin(context, course);
		checkCreativeReach(context, course);
		checkTargetBehind(context, course);
		checkMissDelay(context, course);
		checkMobMotion(context, course);
		context.leaveWorld();
	}

	private static void checkMargin(final ClientGameTestContext context, final Course course) {
		course.stand(X, Course.GROUND, X, SOUTH);
		for (GameVersion version : Features.TARGET_MARGIN.versions()) {
			Settings.choose(context, Features.TARGET_MARGIN, version);
			double pig = context.computeOnClient(client -> widest(client, EntityPig::new, PIG_BELOW_EYES));
			// Its center is half a block above its feet.
			double fireball = context.computeOnClient(client -> widest(client, EntityLargeFireball::new, 0.5));
			LOGGER.info("In {}, the player hits a pig up to {} and a fireball up to {} blocks from its middle", version.id(), pig, fireball);
			double margin = version == GameVersion.VANILLA ? MARGIN : 0.0;
			checkNear(PIG_RADIUS + margin, pig, "how far from its middle a pig can be hit in " + version.id());
			checkNear(0.5 + 1.0, fireball, "how far from its middle a fireball can be hit in " + version.id());
		}
		Settings.choose(context, Features.TARGET_MARGIN, GameVersion.VANILLA);
	}

	/** How far to the side of an entity the player can aim to hit it. */
	private static double widest(final Minecraft client, final Function<World, Entity> factory, final double belowEyes) {
		Vec3 eyes = client.thePlayer.getPositionEyes(1.0F);
		return farthest(client, factory, 0.0, offset -> eyes.addVector(offset, -belowEyes, 2.0));
	}

	/** How far {@code place} can put an entity so that the player still aims at it, or -1. */
	private static double farthest(final Minecraft client, final Function<World, Entity> factory, final double nearest,
			final Function<Double, Vec3> place) {
		Entity target = factory.apply(client.theWorld);
		Vec3 first = place.apply(nearest);
		target.setPosition(first.xCoord, first.yCoord, first.zCoord);
		client.theWorld.addEntityToWorld(TARGET_ID, target);
		double farthest = -1.0;
		for (double distance = nearest; distance < FARTHEST; distance += STEP) {
			Vec3 position = place.apply(distance);
			target.setPosition(position.xCoord, position.yCoord, position.zCoord);
			if (pick(client).entityHit == target) {
				farthest = distance;
			}
		}
		client.theWorld.removeEntityFromWorld(TARGET_ID);
		return farthest;
	}

	private static MovingObjectPosition pick(final Minecraft client) {
		client.entityRenderer.getMouseOver(1.0F);
		return client.objectMouseOver;
	}

	private static void checkNear(final double expected, final double actual, final String what) {
		check(Math.abs(actual - expected) <= STEP + 1.0E-6, what + " should be " + expected + ", was " + actual);
	}

	private static void checkCreativeReach(final ClientGameTestContext context, final Course course) {
		Settings.choose(context, Features.TARGET_MARGIN, GameVersion.V26_4_1);
		BlockPos wall = new BlockPos(0, Course.GROUND + 1, 5);
		for (GameVersion version : Features.CREATIVE_REACH.versions()) {
			Settings.choose(context, Features.CREATIVE_REACH, version);
			// Where in their block the player stands decides how far into the last block they look.
			for (double z : new double[] {0.1, 0.5, 0.9}) {
				course.stand(X, Course.GROUND, z, SOUTH);
				double creative = reach(context, GameType.CREATIVE);
				double survival = reach(context, GameType.SURVIVAL);
				LOGGER.info("From {} in a block, the player reaches {} blocks in creative and {} in survival mode in {}", z, creative, survival,
						version.id());
				checkNear(version == GameVersion.VANILLA ? CREATIVE_REACH - z : CREATIVE_REACH, creative, "the reach in creative mode in " + version.id());
				checkNear(SURVIVAL_REACH, survival, "the reach in survival mode in " + version.id());
			}
			// A block within reach still hides what is behind it.
			course.place(wall, Blocks.stone.getDefaultState());
			course.stand(X, Course.GROUND, 0.5, SOUTH);
			double creative = reach(context, GameType.CREATIVE);
			LOGGER.info("With a block 4.5 blocks away, the player reaches {} blocks in creative mode in {}", creative, version.id());
			checkNear(4.5, creative, "the reach in creative mode to a block in " + version.id());
			course.clear(wall, wall);
		}
		Settings.choose(context, Features.CREATIVE_REACH, GameVersion.VANILLA);
		Settings.choose(context, Features.TARGET_MARGIN, GameVersion.VANILLA);
	}

	/** How far away the near side of a pig can be. */
	private static double reach(final ClientGameTestContext context, final GameType mode) {
		return context.computeOnClient(client -> {
			Vec3 eyes = client.thePlayer.getPositionEyes(1.0F);
			client.playerController.setGameType(mode);
			double reach = farthest(client, EntityPig::new, 2.0, distance -> eyes.addVector(0.0, -PIG_BELOW_EYES, distance + PIG_RADIUS));
			client.playerController.setGameType(GameType.SURVIVAL);
			return reach;
		});
	}

	private static void checkTargetBehind(final ClientGameTestContext context, final Course course) {
		BlockPos block = new BlockPos(0, Course.GROUND + 1, 4);
		course.place(block, Blocks.stone.getDefaultState());
		course.stand(X, Course.GROUND, X, SOUTH);
		for (GameVersion version : Features.TARGET_BEHIND.versions()) {
			Settings.choose(context, Features.TARGET_BEHIND, version);
			checkPick(context, version, block, 2.8, MovingObjectType.ENTITY);
			checkPick(context, version, block, 3.2, version == GameVersion.V1_7_10 ? MovingObjectType.BLOCK : MovingObjectType.MISS);
		}
		Settings.choose(context, Features.TARGET_BEHIND, GameVersion.VANILLA);
		course.clear(block, block);
	}

	/** Checks what the player aims at with a pig {@code distance} blocks away and a block 3.5 blocks away. */
	private static void checkPick(final ClientGameTestContext context, final GameVersion version, final BlockPos block, final double distance,
			final MovingObjectType expected) {
		MovingObjectPosition target = context.computeOnClient(client -> {
			Vec3 eyes = client.thePlayer.getPositionEyes(1.0F);
			Entity pig = new EntityPig(client.theWorld);
			// Vanilla makes it 0.1 blocks bigger.
			pig.setPosition(eyes.xCoord, eyes.yCoord - PIG_BELOW_EYES, eyes.zCoord + distance + PIG_RADIUS + MARGIN);
			client.theWorld.addEntityToWorld(TARGET_ID, pig);
			MovingObjectPosition picked = pick(client);
			client.theWorld.removeEntityFromWorld(TARGET_ID);
			return picked;
		});
		LOGGER.info("With a pig {} blocks away in front of a block in {}, the player aims at {}", distance, version.id(), target);
		check(target.typeOfHit == expected && (expected != MovingObjectType.BLOCK || block.equals(target.getBlockPos())),
				"with a pig " + distance + " blocks away in " + version.id() + ", the player should aim at " + expected + ", aimed at " + target);
	}

	/** The player holds attack while they look into the air, then turns to a block without letting go. */
	private static void checkMissDelay(final ClientGameTestContext context, final Course course) {
		BlockPos block = new BlockPos(0, Course.GROUND + 1, 2);
		course.place(block, Blocks.obsidian.getDefaultState());
		context.runOnClient(client -> WindowFocus.pretend(client, true));
		for (GameVersion version : Features.MISS_DELAY.versions()) {
			Settings.choose(context, Features.MISS_DELAY, version);
			course.stand(X, Course.GROUND, X, NORTH);
			check(context.computeOnClient(client -> client.objectMouseOver.typeOfHit) == MovingObjectType.MISS, "the player should aim at nothing");
			int ticks = ticksToMine(context);
			LOGGER.info("After a miss in {}, mining starts after {} ticks", version.id(), ticks);
			int expected = version == GameVersion.V1_7_10 ? 1 : 10;
			check(ticks == expected, "after a miss in " + version.id() + ", mining should start after " + expected + " ticks, but took " + ticks);
			context.waitTicks(2);
		}
		Settings.choose(context, Features.MISS_DELAY, GameVersion.VANILLA);
		context.runOnClient(client -> WindowFocus.pretend(client, false));
		course.clear(block, block);
	}

	/** How many ticks after the player turned from the air to the block they start to mine it. */
	private static int ticksToMine(final ClientGameTestContext context) {
		context.holdKey(settings -> settings.keyBindAttack);
		context.pressKey(Minecraft.getMinecraft().gameSettings.keyBindAttack);
		context.runOnClient(client -> {
			client.thePlayer.rotationYaw = SOUTH;
			client.thePlayer.prevRotationYaw = SOUTH;
			// 1.8.9 aims where the head looked at the last tick.
			client.thePlayer.rotationYawHead = SOUTH;
			client.thePlayer.prevRotationYawHead = SOUTH;
		});
		int ticks = 0;
		do {
			context.waitTick();
			ticks++;
		} while (ticks < WATCHED_TICKS && !context.computeOnClient(VersionAimGameTest::isMining));
		context.releaseKey(settings -> settings.keyBindAttack);
		return ticks;
	}

	/** The controller only calls it hitting a block after a click, but also goes on with the block it knows. */
	static boolean isMining(final Minecraft client) {
		try {
			return client.playerController.getIsHittingBlock() || MINED.getFloat(client.playerController) > 0.0F;
		} catch (IllegalAccessException e) {
			throw new AssertionError(e);
		}
	}

	/** Tells the client of a mob's speed as after a hit, without the server moving it. */
	private static void checkMobMotion(final ClientGameTestContext context, final Course course) {
		course.stand(X, Course.GROUND, X, SOUTH);
		for (GameVersion version : Features.MOB_MOTION.versions()) {
			Settings.choose(context, Features.MOB_MOTION, version);
			context.runOnClient(client -> {
				Entity pig = new EntityPig(client.theWorld);
				pig.setPosition(X, Course.GROUND, 5.5);
				client.theWorld.addEntityToWorld(TARGET_ID, pig);
			});
			context.waitTicks(2);
			Vec3[] moved = new Vec3[3];
			Vec3 start = context.computeOnClient(client -> {
				Entity pig = client.theWorld.getEntityByID(TARGET_ID);
				pig.setVelocity(0.0, 0.4, 0.4);
				return pig.getPositionVector();
			});
			for (int tick = 0; tick < moved.length; tick++) {
				context.waitTick();
				moved[tick] = context.computeOnClient(client -> client.theWorld.getEntityByID(TARGET_ID).getPositionVector()).subtract(start);
			}
			context.runOnClient(client -> client.theWorld.removeEntityFromWorld(TARGET_ID));
			LOGGER.info("After a hit in {}, the client moves a mob by {}", version.id(), Arrays.toString(moved));
			for (Vec3 way : moved) {
				check(version == GameVersion.V1_7_10 ? way.yCoord > 0.3 && way.zCoord > 0.3 : way.lengthVector() == 0.0,
						"the client should " + (version == GameVersion.V1_7_10 ? "" : "not ") + "move the mob in " + version.id() + ", moved it by " + way);
			}
		}
		Settings.choose(context, Features.MOB_MOTION, GameVersion.VANILLA);
	}
}
