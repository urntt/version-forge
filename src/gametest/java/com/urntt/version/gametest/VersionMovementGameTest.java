package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.mojang.authlib.GameProfile;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** Measures the features that change how the player moves. */
final class VersionMovementGameTest implements ClientGameTest {
	private static final double PRECISION = 1.0E-9;
	/** The id of an entity that only the client knows. */
	private static final int CLIENT_ENTITY = -100;
	private static final int PUSH_TICKS = 40;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		checkVelocityCutoff(context);
		checkPushedPlayer(context);
		checkPushedMobs(context);
		context.leaveWorld();
	}

	/** 1.8.9 stops each axis below 0.005; 26.4.1 stops both horizontal axes while the speed along them is below 0.003. */
	private static void checkVelocityCutoff(final ClientGameTestContext context) {
		Settings.choose(context, Features.VELOCITY_CUTOFF, GameVersion.V1_8_9);
		JumpHeight.check(context, JumpHeight.IN_1_8_9, "in 1.8.9");
		checkSlide(context, 0.0049, 0.0, false);
		checkSlide(context, 0.0051, 0.0, true);

		Settings.choose(context, Features.VELOCITY_CUTOFF, GameVersion.V26_4_1);
		JumpHeight.check(context, JumpHeight.IN_26_4_1, "in 26.4.1");
		checkSlide(context, 0.0031, 0.0, true);
		// Together these are above the limit, and the next pair is below it.
		checkSlide(context, 0.0022, 0.0022, true);
		checkSlide(context, 0.0021, 0.0021, false);
		Settings.choose(context, Features.VELOCITY_CUTOFF, GameVersion.VANILLA);
	}

	/** Gives the standing player a small speed and checks whether it moves the player in the next tick. */
	private static void checkSlide(final ClientGameTestContext context, final double motionX, final double motionZ,
			final boolean moves) {
		double[] start = context.computeOnClient(client -> {
			client.thePlayer.motionX = motionX;
			client.thePlayer.motionZ = motionZ;
			return new double[] {client.thePlayer.posX, client.thePlayer.posZ};
		});
		context.waitTick();
		double[] end = context.computeOnClient(client -> new double[] {client.thePlayer.posX, client.thePlayer.posZ});
		double movedX = end[0] - start[0];
		double movedZ = end[1] - start[1];
		LOGGER.info("The speed ({}, {}) moved the player by ({}, {})", motionX, motionZ, movedX, movedZ);
		check(Math.abs(movedX - (moves ? motionX : 0.0)) < PRECISION && Math.abs(movedZ - (moves ? motionZ : 0.0)) < PRECISION,
				"the speed (" + motionX + ", " + motionZ + ") should " + (moves ? "move" : "not move") + " the player, but moved it by ("
						+ movedX + ", " + movedZ + ")");
	}

	/**
	 * Lets entities that only the client knows push the player from 0.3 blocks beside them. In 26.4.1 the player gets away
	 * from all but a bat, which pushes nobody; in 1.8.9 the player stays.
	 */
	private static void checkPushedPlayer(final ClientGameTestContext context) {
		Function<World, Entity> pig = EntityPig::new;
		Function<World, Entity> player = world -> new EntityOtherPlayerMP(world, new GameProfile(new UUID(0L, 1L), "Other"));
		Settings.choose(context, Features.ENTITY_PUSH, GameVersion.V1_8_9);
		check(pushedBy(context, pig) == 0.0 && pushedBy(context, player) == 0.0, "nothing should push the player in 1.8.9");
		Settings.choose(context, Features.ENTITY_PUSH, GameVersion.V26_4_1);
		double byPig = pushedBy(context, pig);
		double byPlayer = pushedBy(context, player);
		LOGGER.info("In 26.4.1, a pig pushed the player {} blocks away, and another player {}", byPig, byPlayer);
		// Half the width of the two, less the 0.3 blocks between them at the start.
		check(byPig > 0.45 && byPig < 0.75, "a pig should push the player until they do not touch, was " + byPig);
		check(byPlayer > 0.3 && byPlayer < 0.6, "a player should push the player until they do not touch, was " + byPlayer);
		check(pushedBy(context, EntityBat::new) == 0.0, "a bat should push nobody");
		Settings.choose(context, Features.ENTITY_PUSH, GameVersion.VANILLA);
	}

	/** How far an entity beside the player moves the player away from it. */
	private static double pushedBy(final ClientGameTestContext context, final Function<World, Entity> type) {
		double start = context.computeOnClient(client -> {
			EntityPlayerSP player = client.thePlayer;
			Entity entity = type.apply(client.theWorld);
			entity.setPosition(player.posX + 0.3, player.posY, player.posZ);
			if (entity instanceof EntityOtherPlayerMP) {
				entity.setPositionAndRotation2(player.posX + 0.3, player.posY, player.posZ, 0.0F, 0.0F, 1, false);
			}
			client.theWorld.addEntityToWorld(CLIENT_ENTITY, entity);
			return player.posX;
		});
		context.waitTicks(PUSH_TICKS);
		return context.computeOnClient(client -> {
			Entity entity = client.theWorld.removeEntityFromWorld(CLIENT_ENTITY);
			check(entity.motionX == 0.0 && Math.abs(entity.posX - start - 0.3) < PRECISION,
					"the client should leave the other entity where the server put it");
			return start - client.thePlayer.posX;
		});
	}

	/**
	 * Measures the speeds that one tick of pushing gives a pig and the one it pushes on the server, while they touch, while
	 * they are 0.1 blocks apart, and while they touch and the other one, or the first one, is on a ladder, the other one
	 * sleeps, or both ride the same animal, the other one on top.
	 */
	private static void checkPushedMobs(final ClientGameTestContext context) {
		Settings.choose(context, Features.ENTITY_PUSH, GameVersion.V1_8_9);
		checkPushedPigs(context, "0.027 0.027, 0.050 0.050, 0.027 0.027, 0.027 0.027, 0.027 0.027, 0.027 0.027");
		Settings.choose(context, Features.ENTITY_PUSH, GameVersion.V26_4_1);
		checkPushedPigs(context, "0.027 0.027, 0.000 0.000, 0.000 0.000, 0.000 0.027, 0.000 0.000, 0.000 0.000");
		Settings.choose(context, Features.ENTITY_PUSH, GameVersion.VANILLA);
	}

	private static void checkPushedPigs(final ClientGameTestContext context, final String expected) {
		String speeds = context.computeOnServer(server -> {
			World world = GameRuleValues.world(server);
			BlockPos pos = new BlockPos(GameRuleValues.player(server)).up(20);
			return String.join(", ", pushedPigs(world, pos, 0.3, (first, second) -> { }),
					pushedPigs(world, pos, 1.0, (first, second) -> { }),
					pushedPigs(world, pos, 0.3, (first, second) -> second.onLadder = true),
					pushedPigs(world, pos, 0.3, (first, second) -> first.onLadder = true),
					pushedPigs(world, pos, 0.3, (first, second) -> second.sleeping = true),
					pushedPigs(world, pos, 0.3, (first, second) -> {
						EntityPig between = new EntityPig(world);
						between.ridingEntity = first;
						second.ridingEntity = between;
					}));
		});
		LOGGER.info("Pigs push each other with the speeds {}", speeds);
		check(speeds.equals(expected), "pigs should push each other with the speeds " + expected + ", was " + speeds);
	}

	private static String pushedPigs(final World world, final BlockPos pos, final double distance,
			final BiConsumer<PosedPig, PosedPig> pose) {
		PosedPig first = new PosedPig(world);
		PosedPig second = new PosedPig(world);
		first.setPosition(pos.getX(), pos.getY(), pos.getZ());
		second.setPosition(pos.getX() + distance, pos.getY(), pos.getZ());
		world.spawnEntityInWorld(first);
		world.spawnEntityInWorld(second);
		pose.accept(first, second);
		first.collideWithNearbyEntities();
		second.ridingEntity = null;
		world.removeEntity(first);
		world.removeEntity(second);
		check(first.motionX <= 0.0 && second.motionX >= 0.0, "pigs should push each other apart");
		return String.format("%.3f %.3f", Math.abs(first.motionX), second.motionX);
	}

	/** A pig that can be on a ladder or asleep without either. */
	private static final class PosedPig extends EntityPig {
		private boolean onLadder;
		private boolean sleeping;

		private PosedPig(final World world) {
			super(world);
		}

		@Override
		public boolean isOnLadder() {
			return this.onLadder;
		}

		@Override
		public boolean isPlayerSleeping() {
			return this.sleeping;
		}

		@Override
		protected void collideWithNearbyEntities() {
			super.collideWithNearbyEntities();
		}
	}
}
