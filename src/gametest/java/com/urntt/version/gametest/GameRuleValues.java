package com.urntt.version.gametest;

import com.urntt.version.gamerule.NewerGameRule;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.WorldServer;

/** What the tests of the game rules share: setting a rule, and reaching the world and its player on the server. */
final class GameRuleValues {
	/** How many blocks around the origin have to be loaded; entities only move with 32 around them. */
	private static final int LOADED_REACH = 80;
	private static final int CHUNK_TICKS = 400;
	private static final int CLIENT_TICKS = 2;

	private GameRuleValues() {
	}

	/** Sets {@code rule} with {@code /gamerule}. */
	static void set(final ClientGameTestContext context, final NewerGameRule rule, final Object value) {
		context.runCommand("gamerule " + rule.id() + " " + value);
	}

	/** Restores 1.8.9's behavior. */
	static void reset(final ClientGameTestContext context, final NewerGameRule rule) {
		set(context, rule, rule.defaultValue());
	}

	/**
	 * Moves the player and the world's spawn point to the origin, so that a test's places lie in loaded chunks: a superflat
	 * world may put them hundreds of blocks away.
	 */
	static void moveToOrigin(final ClientGameTestContext context) {
		context.runCommand("setworldspawn 0 4 0");
		context.runCommand("tp @a 0.5 4 0.5");
		for (int ticks = 0; !context.computeOnServer(GameRuleValues::hasLoadedOrigin); ticks++) {
			ClientGameTestContext.check(ticks < CHUNK_TICKS, "the chunks around the origin should load");
			context.waitTick();
		}
		context.waitFor("the player at the origin", client -> client.thePlayer.onGround && Math.abs(client.thePlayer.posX) < 1.0);
	}

	private static boolean hasLoadedOrigin(final MinecraftServer server) {
		return world(server).isAreaLoaded(BlockPos.ORIGIN, LOADED_REACH);
	}

	/**
	 * Lets the server run {@code ticks} ticks, or fewer if a screen opens that pauses the game. The client is not a clock for
	 * that: it may be faster after a pause.
	 */
	static void waitForServer(final ClientGameTestContext context, final int ticks) {
		int end = context.computeOnServer(server -> server.getTickCounter()) + ticks;
		context.waitFor("the server's tick " + end, client -> client.getIntegratedServer().getTickCounter() >= end || client.isGamePaused());
	}

	/**
	 * Waits until the client knows what the server did in its next {@code ticks} ticks. A server that was slow catches up
	 * with many ticks at once, so the client gets some of its own too.
	 */
	static void waitForAnswer(final ClientGameTestContext context, final int ticks) {
		waitForServer(context, ticks);
		context.waitTicks(CLIENT_TICKS);
	}

	static WorldServer world(final MinecraftServer server) {
		return server.worldServerForDimension(0);
	}

	static EntityPlayerMP player(final MinecraftServer server) {
		return server.getConfigurationManager().getPlayerList().get(0);
	}

	/** Calls a method of the game that only it may call, by its name in the development environment. */
	static void call(final Object target, final Class<?> owner, final String name, final Integer... arguments) {
		try {
			Class<?>[] types = new Class<?>[arguments.length];
			Arrays.fill(types, int.class);
			Method method = owner.getDeclaredMethod(name, types);
			method.setAccessible(true);
			method.invoke(target, (Object[]) arguments);
		} catch (IllegalAccessException | NoSuchMethodException e) {
			throw new AssertionError(e);
		} catch (InvocationTargetException e) {
			throw new AssertionError(e.getCause());
		}
	}

	/** Finds a field of the game that only it may use, by its name in the development environment. */
	static Field field(final Class<?> owner, final String name) {
		try {
			Field field = owner.getDeclaredField(name);
			field.setAccessible(true);
			return field;
		} catch (NoSuchFieldException e) {
			throw new AssertionError(e);
		}
	}
}
