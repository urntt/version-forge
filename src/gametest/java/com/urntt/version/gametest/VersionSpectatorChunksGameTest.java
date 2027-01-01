package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraft.world.gen.ChunkProviderServer;

/** Tests which chunks the server loads for spectators with {@link NewerGameRule#SPECTATORS_GENERATE_CHUNKS}. */
final class VersionSpectatorChunksGameTest implements ClientGameTest {
	private static final int HEIGHT = 30;
	private static final int TICKS = 60;
	/** How many chunks around the player the test looks at. All of them lie in every view distance. */
	private static final int REACH = 1;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		GameRuleValues.moveToOrigin(context);
		int spawn = context.computeOnServer(VersionSpectatorChunksGameTest::loaded);
		check(spawn > 0, "the chunks around the spawn should be loaded");
		setSpectator(context, true);

		fly(context, 10000);
		expect(context, 10000, true, true, "spectators should load chunks by default");

		GameRuleValues.set(context, NewerGameRule.SPECTATORS_GENERATE_CHUNKS, false);
		GameRuleValues.waitForAnswer(context, TICKS);
		expect(context, 10000, false, false, "the rule should let go of a spectator's chunks");
		int before = context.computeOnServer(VersionSpectatorChunksGameTest::loaded);
		for (int x = 20000; x < 20400; x += 50) {
			fly(context, x);
		}
		expect(context, 20350, false, false, "spectators should load nothing with the rule");
		int after = context.computeOnServer(VersionSpectatorChunksGameTest::loaded);
		LOGGER.info("Chunks: {} are loaded before a spectator flies, and {} after that", before, after);
		check(after <= before, "a flight should load nothing, but there are " + after + " chunks after it instead of " + before);
		check(context.computeOnServer(server -> !isSaved(server, 20350)), "a flight should make no chunks");

		fly(context, 0);
		expect(context, 0, true, true, "spectators should see the chunks around the spawn");

		checkOthers(context);
		checkModes(context);
		checkReturning(context);
		context.leaveWorld();
	}

	private static void setSpectator(final ClientGameTestContext context, final boolean isSpectator) {
		context.runCommand("gamemode " + (isSpectator ? "spectator" : "creative") + " @p");
		context.waitFor("the game mode", client -> client.thePlayer.isSpectator() == isSpectator);
	}

	private static void fly(final ClientGameTestContext context, final int x) {
		// With another player around, the nearest one could be them.
		context.runCommand("tp " + context.computeOnClient(client -> client.thePlayer.getName()) + " " + x + " " + HEIGHT + " 0");
		context.waitFor("the player at " + x, client -> Math.abs(client.thePlayer.posX - x) < 1.0);
		GameRuleValues.waitForAnswer(context, TICKS);
	}

	/** Checks the chunks around a place, on the server and on the client. */
	private static void expect(final ClientGameTestContext context, final int x, final boolean isLoaded, final boolean isSeen, final String message) {
		int loaded = context.computeOnServer(server -> loadedAround(server, x));
		int seen = context.computeOnClient(client -> seenAround(client, x));
		int all = (2 * REACH + 1) * (2 * REACH + 1);
		LOGGER.info("Chunks: {} and {} of {} at {}: {}", loaded, seen, all, x, message);
		check(loaded == (isLoaded ? all : 0), message + ", but the server has " + loaded + " of " + all);
		check(seen == (isSeen ? all : 0), message + ", but the client has " + seen + " of " + all);
	}

	private static int loaded(final MinecraftServer server) {
		return world(server).theChunkProviderServer.getLoadedChunkCount();
	}

	private static int loadedAround(final MinecraftServer server, final int x) {
		ChunkProviderServer chunks = world(server).theChunkProviderServer;
		int loaded = 0;
		for (int i = -REACH; i <= REACH; i++) {
			for (int j = -REACH; j <= REACH; j++) {
				loaded += chunks.chunkExists((x >> 4) + i, j) ? 1 : 0;
			}
		}
		return loaded;
	}

	private static int seenAround(final Minecraft client, final int x) {
		int seen = 0;
		for (int i = -REACH; i <= REACH; i++) {
			for (int j = -REACH; j <= REACH; j++) {
				Chunk chunk = client.theWorld.getChunkFromChunkCoords((x >> 4) + i, j);
				seen += chunk.isEmpty() || chunk.getTopFilledSegment() == 0 && chunk.getBlockStorageArray()[0] == null ? 0 : 1;
			}
		}
		return seen;
	}

	private static boolean isSaved(final MinecraftServer server, final int x) {
		AnvilChunkLoader files = (AnvilChunkLoader) world(server).theChunkProviderServer.chunkLoader;
		return files.chunkExists(world(server), x >> 4, 0);
	}

	/** Spectators see what is loaded for someone else, for as long as that is so. */
	private static void checkOthers(final ClientGameTestContext context) {
		int x = 30000;
		fly(context, x);
		expect(context, x, false, false, "nothing should be loaded before anyone else is there");
		int before = context.computeOnServer(server -> player(server).ticksExisted);
		GameRuleValues.waitForAnswer(context, TICKS);
		int ticks = context.computeOnServer(server -> player(server).ticksExisted) - before;
		LOGGER.info("The server updates a spectator with nothing loaded around them {} times in about {} ticks", ticks, TICKS);
		check(ticks >= TICKS / 2, "a spectator with nothing loaded around them should be updated in each tick, but is so " + ticks + " times");
		// The client only sees them with the chunk they are in.
		int other = SecondPlayer.join(context, player -> {
			player.setPositionAndRotation(x + 0.5, HEIGHT, 0.5, 0.0F, 0.0F);
			player.setGameType(WorldSettings.GameType.CREATIVE);
			((WorldServer) player.worldObj).getPlayerManager().addPlayer(player);
		});
		GameRuleValues.waitForAnswer(context, TICKS);
		expect(context, x, true, true, "a spectator should see what another player loads");
		context.runOnServer(server -> {
			world(server).getPlayerManager().removePlayer(SecondPlayer.get(server, other));
			SecondPlayer.get(server, other).setPosition(0.5, 4, 2.5);
		});
		GameRuleValues.waitForAnswer(context, TICKS);
		expect(context, x, false, false, "a spectator should not keep what another player has loaded");
		checkMoment(context, x);
		context.runOnServer(server -> {
			EntityPlayerMP player = SecondPlayer.get(server, other);
			player.setPosition(x + 0.5, HEIGHT, 0.5);
			world(server).getPlayerManager().addPlayer(player);
		});
		GameRuleValues.waitForAnswer(context, TICKS);
		expect(context, x, true, true, "a spectator should see it again when the other player is back");
		fly(context, x + 2000);
		fly(context, x);
		expect(context, x, true, true, "a spectator should see what another player has loaded before");
		checkEdge(context, x);
		context.runOnServer(server -> {
			world(server).getPlayerManager().removePlayer(SecondPlayer.get(server, other));
			SecondPlayer.get(server, other).setPosition(0.5, 4, 2.5);
		});
		SecondPlayer.leave(context, other);
	}

	/** What something loads for a moment is not for anyone to see, as they would not be told that it is gone again. */
	private static void checkMoment(final ClientGameTestContext context, final int x) {
		context.runOnServer(server -> {
			ChunkProviderServer chunks = world(server).theChunkProviderServer;
			for (int i = -REACH - 1; i <= REACH + 1; i++) {
				for (int j = -REACH - 1; j <= REACH + 1; j++) {
					chunks.loadChunk((x >> 4) + i, j);
				}
			}
		});
		GameRuleValues.waitForAnswer(context, TICKS);
		expect(context, x, true, false, "a spectator should not see what is only loaded for a moment");
		context.runOnServer(server -> {
			for (int i = -REACH - 1; i <= REACH + 1; i++) {
				for (int j = -REACH - 1; j <= REACH + 1; j++) {
					world(server).theChunkProviderServer.dropChunk((x >> 4) + i, j);
				}
			}
		});
		GameRuleValues.waitForAnswer(context, TICKS);
		expect(context, x, false, false, "nothing should be loaded after that moment");
	}

	/** The server takes its time with the chunks around a player. */
	private static void waitUntilLoaded(final ClientGameTestContext context) {
		for (int before = -1, now = 0; before != now;) {
			before = context.computeOnServer(VersionSpectatorChunksGameTest::loaded);
			GameRuleValues.waitForAnswer(context, TICKS);
			now = context.computeOnServer(VersionSpectatorChunksGameTest::loaded);
		}
	}

	/** Just outside what is loaded for the other player at {@code x}, where the game would not update anyone. */
	private static void checkEdge(final ClientGameTestContext context, final int x) {
		fly(context, x - 2000);
		waitUntilLoaded(context);
		int edge = x - 16 * (context.computeOnServer(server -> server.getConfigurationManager().getViewDistance()) + 1);
		// The game only sends chunks whose light is finished, and finishes it once the chunks next to them are loaded. It may
		// load these for grass that spreads, and lets go of them when it saves.
		context.runOnServer(server -> {
			world(server).disableLevelSaving = true;
			for (int j = -REACH - 1; j <= REACH + 1; j++) {
				world(server).theChunkProviderServer.loadChunk(edge >> 4, j);
			}
		});
		GameRuleValues.waitForAnswer(context, TICKS);
		int before = context.computeOnServer(server -> loadedAround(server, edge));
		fly(context, edge);
		int loaded = context.computeOnServer(server -> loadedAround(server, edge));
		int seen = context.computeOnClient(client -> seenAround(client, edge));
		int row = 2 * REACH + 1;
		LOGGER.info("Chunks: {} are around a place just outside what another player loads, {} once a spectator is there, who sees {}", before, loaded, seen);
		check(before == 2 * row, "the chunks next to those of the other player should be loaded too, but there are " + before);
		check(loaded == before, "a spectator should load nothing, but there are " + loaded + " chunks instead of " + before);
		check(seen == row, "a spectator just outside should see the " + row + " chunks next to them, but sees " + seen);
		context.runOnServer(server -> world(server).disableLevelSaving = false);
	}

	private static void checkModes(final ClientGameTestContext context) {
		int x = 40000;
		fly(context, x);
		expect(context, x, false, false, "nothing should be loaded for a spectator");
		setSpectator(context, false);
		GameRuleValues.waitForAnswer(context, TICKS);
		expect(context, x, true, true, "who no longer spectates should load the chunks");
		context.runOnClient(client -> client.thePlayer.capabilities.isFlying = true);
		setSpectator(context, true);
		GameRuleValues.waitForAnswer(context, TICKS);
		expect(context, x, false, false, "who spectates again should let go of them");
		GameRuleValues.reset(context, NewerGameRule.SPECTATORS_GENERATE_CHUNKS);
		GameRuleValues.waitForAnswer(context, TICKS);
		expect(context, x, true, true, "a spectator should load them again without the rule");
		GameRuleValues.set(context, NewerGameRule.SPECTATORS_GENERATE_CHUNKS, false);
	}

	/** A spectator who joins far out gets the one chunk they are in, like in 26.4.1. */
	private static void checkReturning(final ClientGameTestContext context) {
		int x = 50000;
		fly(context, x);
		context.reopenWorld();
		GameRuleValues.waitForAnswer(context, TICKS);
		int loaded = context.computeOnServer(server -> loadedAround(server, x));
		LOGGER.info("Chunks: {} are loaded for a spectator who joins", loaded);
		check(loaded <= 1, "a spectator who joins should load no more than one chunk, but there are " + loaded);
	}
}
