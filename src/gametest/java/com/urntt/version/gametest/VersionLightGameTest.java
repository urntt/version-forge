package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.waitForServer;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.water.LitChunk;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;

/** Measures how much light water and ice take away, and whether the light around the player follows a change of that. */
final class VersionLightGameTest implements ClientGameTest {
	private static final int DEPTH = 10;
	/** Straddles four chunks. */
	private static final BlockPos TANK = new BlockPos(16, Course.GROUND, 16);
	private static final BlockPos ICE = new BlockPos(24, Course.GROUND, 8);
	private static final int RELIGHT_TICKS = 100;
	private static final String OLDER = "12 9 0, 12";
	private static final String NEWER = "14 13 10, 14";

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		GameRuleValues.moveToOrigin(context);
		Settings.choose(context, Features.WATER_LIGHT, GameVersion.V26_4_1);
		waitForServer(context, RELIGHT_TICKS);
		build(context, course);
		measure(context, "in water that was placed with 26.4.1", NEWER);
		checkConsistency(context);
		checkRemoval(context);
		checkClient(context);
		VersionDamageGameTest.compare(context, Features.WATER_LIGHT, "the light 1, 2, and 5 blocks below the water of a new chunk",
				test -> test.computeOnServer(server -> newChunk(world(server))), "12 9 0", "14 13 10");
		VersionDamageGameTest.compare(context, Features.WATER_LIGHT, "whether ice melts with a light of 9, and of 11", VersionLightGameTest::melt, "true true",
				"false true");
		Settings.choose(context, Features.WATER_LIGHT, GameVersion.V26_4_1);
		waitForServer(context, RELIGHT_TICKS);
		// What only the client gets wrong, and what does not depend on the water, is only right again once the server sends the chunk.
		BlockPos air = TANK.add(3, 5, 0);
		context.runOnClient(client -> client.theWorld.setLightFor(EnumSkyBlock.SKY, air, 3));
		Settings.choose(context, Features.WATER_LIGHT, GameVersion.VANILLA);
		waitForServer(context, RELIGHT_TICKS);
		measure(context, "after the change to 1.8.9", OLDER);
		checkConsistency(context);
		check(context.computeOnClient(client -> client.theWorld.getLightFor(EnumSkyBlock.SKY, air)) == 15, "the server should send the light again");
		check(context.computeOnServer(server -> Blocks.water.getLightOpacity()) == 3, "grass below water should still see that water takes 3 levels");

		context.reopenWorld();
		measure(context, "after a restart with 1.8.9", OLDER);
		context.runOnServer(server -> noteChunks(world(server), "after a restart with 1.8.9", false));
		Settings.choose(context, Features.WATER_LIGHT, GameVersion.V26_4_1);
		waitForServer(context, RELIGHT_TICKS);
		measure(context, "after the change to 26.4.1", NEWER);
		checkConsistency(context);
		context.reopenWorld();
		context.runOnServer(server -> noteChunks(world(server), "after a restart with 26.4.1", true));
		measure(context, "after a restart with 26.4.1", NEWER);
		context.leaveWorld();
		Settings.choose(context, Features.WATER_LIGHT, GameVersion.VANILLA);
	}

	/** Builds a tank of water below the sky, and a tunnel with a glowstone behind ice. */
	private static void build(final ClientGameTestContext context, final Course course) {
		IBlockState stone = Blocks.stone.getDefaultState();
		course.fill(TANK.add(-3, 0, -3), TANK.add(2, DEPTH - 1, 2), stone);
		course.fill(TANK.add(-2, 0, -2), TANK.add(1, DEPTH - 1, 1), Blocks.water.getDefaultState());
		course.fill(ICE.add(-1, 0, -1), ICE.add(4, 2, 1), stone);
		course.place(ICE.up(), Blocks.glowstone.getDefaultState());
		course.place(ICE.add(1, 1, 0), Blocks.ice.getDefaultState());
		course.place(ICE.add(2, 1, 0), Blocks.air.getDefaultState());
	}

	private static void measure(final ClientGameTestContext context, final String when, final String expected) {
		String onServer = context.computeOnServer(server -> light(world(server)));
		String onClient = context.computeOnClient(client -> light(client.theWorld));
		LOGGER.info("The light 1, 2, and 5 blocks below the water, and in ice, {}: {} on the server and {} on the client", when, onServer, onClient);
		check(onServer.equals(expected), "the light on the server " + when + " should be " + expected + ", but is " + onServer);
		check(onClient.equals(expected), "the light on the client " + when + " should be " + expected + ", but is " + onClient);
	}

	private static String light(final World world) {
		List<String> levels = new ArrayList<>();
		for (int depth : new int[] {1, 2, 5}) {
			levels.add(String.valueOf(world.getLightFor(EnumSkyBlock.SKY, TANK.up(DEPTH - depth))));
		}
		return String.join(" ", levels) + ", " + world.getLightFor(EnumSkyBlock.BLOCK, ICE.add(1, 1, 0));
	}

	/** No light around the tank should be left that the game would work out differently. */
	private static void checkConsistency(final ClientGameTestContext context) {
		String wrong = context.computeOnServer(server -> {
			World world = world(server);
			for (BlockPos pos : BlockPos.getAllInBox(TANK.add(-6, 0, -6), TANK.add(5, DEPTH + 2, 5))) {
				int light = world.getLightFor(EnumSkyBlock.SKY, pos);
				if (world.checkLightFor(EnumSkyBlock.SKY, pos) && world.getLightFor(EnumSkyBlock.SKY, pos) != light) {
					return pos + " " + light;
				}
			}
			return "";
		});
		check(wrong.isEmpty(), "the light should not change when the game looks again, but does at " + wrong);
	}

	/** Light that goes out should not leave any behind. */
	private static void checkRemoval(final ClientGameTestContext context) {
		String left = context.computeOnServer(server -> {
			World world = world(server);
			world.setBlockState(TANK.up(4), Blocks.glowstone.getDefaultState());
			check(world.getLightFor(EnumSkyBlock.BLOCK, TANK.up(6)) == 13, "two blocks above a glowstone in the water, there should be a light of 13");
			world.setBlockState(TANK.up(4), Blocks.water.getDefaultState());
			for (BlockPos pos : BlockPos.getAllInBox(TANK.add(-2, 0, -2), TANK.add(1, DEPTH + 2, 1))) {
				if (world.getLightFor(EnumSkyBlock.BLOCK, pos) > 0) {
					return pos + " " + world.getLightFor(EnumSkyBlock.BLOCK, pos);
				}
			}
			return "";
		});
		check(left.isEmpty(), "without the glowstone, there should be no light, but there is at " + left);
	}

	/** The client works out the light by itself where what the server sent does not fit what the player has chosen. */
	private static void checkClient(final ClientGameTestContext context) {
		waitForServer(context, 20);
		context.runOnClient(client -> {
			noteChunks(client.theWorld, "that the server sent with 26.4.1", true);
			for (BlockPos pos : BlockPos.getAllInBox(TANK.add(-2, 0, -2), TANK.add(1, DEPTH - 1, 1))) {
				client.theWorld.setLightFor(EnumSkyBlock.SKY, pos, 0);
				((LitChunk) client.theWorld.getChunkFromBlockCoords(pos)).version$setNewerLight(false);
			}
		});
		context.waitTicks(RELIGHT_TICKS);
		measure(context, "after the client had none", NEWER);
	}

	/** The light of a chunk full of water that has just been generated, before anything around it counts. */
	private static String newChunk(final World world) {
		ChunkPrimer blocks = new ChunkPrimer();
		for (int i = 0; i < 16 * 16 * DEPTH; i++) {
			blocks.setBlockState(i / DEPTH / 16, i % DEPTH, i / DEPTH % 16, Blocks.water.getDefaultState());
		}
		Chunk chunk = new Chunk(world, blocks, 0, 0);
		chunk.generateSkylightMap();
		return chunk.getLightFor(EnumSkyBlock.SKY, new BlockPos(8, DEPTH - 1, 8)) + " " + chunk.getLightFor(EnumSkyBlock.SKY, new BlockPos(8, DEPTH - 2, 8))
				+ " " + chunk.getLightFor(EnumSkyBlock.SKY, new BlockPos(8, DEPTH - 5, 8));
	}

	private static String melt(final ClientGameTestContext context) {
		return context.computeOnServer(server -> melt(world(server), 9) + " " + melt(world(server), 11));
	}

	private static boolean melt(final World world, final int light) {
		BlockPos pos = TANK.add(6, 0, 6);
		world.setBlockState(pos, Blocks.ice.getDefaultState());
		world.setLightFor(EnumSkyBlock.BLOCK, pos, light);
		Blocks.ice.updateTick(world, pos, world.getBlockState(pos), world.rand);
		boolean isMelted = world.getBlockState(pos).getBlock() != Blocks.ice;
		world.setBlockToAir(pos);
		return isMelted;
	}

	private static void noteChunks(final World world, final String when, final boolean isNewer) {
		Chunk chunk = world.getChunkFromBlockCoords(TANK);
		check(((LitChunk) chunk).version$hasNewerLight() == isNewer, "the chunk should know its light " + when);
	}
}
