package com.urntt.version.gametest;

import com.google.common.util.concurrent.ListenableFuture;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.Language;
import net.minecraft.client.resources.LanguageManager;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.network.NetworkManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Mouse;

/**
 * Drives a running client from the test thread, in the spirit of Fabric's client game test API. The client and the
 * test take turns: at the end of each tick the client waits, and runs whatever the test asks for, until the test lets
 * it run on with {@link #waitTicks}. So a test that waits a tick and then reads a value sees every tick exactly once,
 * however fast the machine is. The integrated server keeps its own pace.
 */
final class ClientGameTestContext {
	static final Logger LOGGER = LogManager.getLogger("version-gametest");

	private static final long TIMEOUT_MILLIS = TimeUnit.MINUTES.toMillis(2);
	/** How long a tick may take on a busy machine that draws without a graphics card. */
	private static final long SLOW_TICK_MILLIS = 1000L;
	/** Frames to wait before a screenshot: the one being drawn may show an older state. */
	private static final int SCREENSHOT_DELAY_FRAMES = 2;
	/** How often to look whether the player has joined the server. */
	private static final long SERVER_POLL_MILLIS = 20;
	/** Enough for what the server sends right after the player has joined. */
	private static final long PACKETS_MILLIS = 500;

	private final Minecraft minecraft = Minecraft.getMinecraft();
	private final Object lock = new Object();
	/** Work for the waiting client; guarded by {@link #lock}. */
	private final Queue<FutureTask<?>> clientTasks = new ArrayDeque<>();
	/** How many more ticks the client may run before it waits again; guarded by {@link #lock}. */
	private int ticksToRun;
	/** Whether the client no longer waits for the test; guarded by {@link #lock}. */
	private boolean released;
	private int worldCount;

	/** Runs after every other handler of the tick. */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onClientTick(final TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}
		synchronized (this.lock) {
			if (this.ticksToRun > 0) {
				this.ticksToRun--;
				this.lock.notifyAll();
			}
		}
		FutureTask<?> task;
		while ((task = this.nextTask()) != null) {
			task.run();
		}
	}

	/** Waits for the test's next request: a task to run, or {@code null} to run on. */
	private FutureTask<?> nextTask() {
		synchronized (this.lock) {
			while (this.clientTasks.isEmpty() && this.ticksToRun == 0 && !this.released) {
				try {
					this.lock.wait();
				} catch (InterruptedException e) {
					throw new AssertionError(e);
				}
			}
			return this.clientTasks.poll();
		}
	}

	/** Lets the client run freely again, once the tests are done. */
	void release() {
		synchronized (this.lock) {
			this.released = true;
			this.lock.notifyAll();
		}
	}

	/** Runs {@code function} on the client thread, between two ticks, and returns its result. */
	<T> T computeOnClient(final Function<Minecraft, T> function) {
		FutureTask<T> future = new FutureTask<>(() -> function.apply(this.minecraft));
		synchronized (this.lock) {
			this.clientTasks.add(future);
			this.lock.notifyAll();
		}
		return await(future, "client task");
	}

	void runOnClient(final Consumer<Minecraft> action) {
		this.computeOnClient(client -> {
			action.accept(client);
			return null;
		});
	}

	/** The time in milliseconds for measuring how long something takes, which goes on evenly even if someone sets the clock. */
	static long now() {
		return TimeUnit.NANOSECONDS.toMillis(System.nanoTime());
	}

	/** Lets the client run {@code count} ticks and returns when the last one is over. */
	void waitTicks(final int count) {
		long deadline = now() + TIMEOUT_MILLIS + count * SLOW_TICK_MILLIS;
		synchronized (this.lock) {
			this.ticksToRun += count;
			this.lock.notifyAll();
			while (this.ticksToRun > 0) {
				long remaining = deadline - now();
				if (remaining <= 0) {
					logThreadDump();
					throw new AssertionError("timed out waiting for " + count + " ticks");
				}
				try {
					this.lock.wait(remaining);
				} catch (InterruptedException e) {
					throw new AssertionError(e);
				}
			}
		}
	}

	void waitTick() {
		this.waitTicks(1);
	}

	/** Lets the client run until {@code condition} holds at the end of a tick, which it may already. */
	void waitFor(final String description, final Predicate<Minecraft> condition) {
		long deadline = now() + TIMEOUT_MILLIS;
		while (!this.computeOnClient(condition::test)) {
			if (now() > deadline) {
				logThreadDump();
				throw new AssertionError("timed out waiting for " + description);
			}
			this.waitTick();
		}
	}

	/**
	 * Waits until the client has run every task queued with {@link Minecraft#addScheduledTask} so far, which includes
	 * the packets it has received.
	 */
	void waitForScheduledTasks() {
		ListenableFuture<Object> done = this.minecraft.addScheduledTask(() -> {
		});
		this.waitFor("the client's scheduled tasks", client -> done.isDone());
	}

	void waitForFrames(final int count) {
		long target = this.computeOnClient(client -> FrameCounter.frames()) + count;
		this.waitFor(count + " frames", client -> FrameCounter.frames() >= target);
	}

	void holdKey(final Function<GameSettings, KeyBinding> key) {
		this.setKeyState(key, true);
	}

	void releaseKey(final Function<GameSettings, KeyBinding> key) {
		this.setKeyState(key, false);
	}

	private void setKeyState(final Function<GameSettings, KeyBinding> key, final boolean pressed) {
		this.runOnClient(client -> KeyBinding.setKeyBindState(key.apply(client.gameSettings).getKeyCode(), pressed));
	}

	KeyBinding keyBinding(final String name) {
		return this.computeOnClient(client -> {
			for (KeyBinding key : client.gameSettings.keyBindings) {
				if (key.getKeyDescription().equals(name)) {
					return key;
				}
			}
			throw new AssertionError("no key binding named " + name);
		});
	}

	/** Binds the key binding {@code name}, which is unbound by default, to {@code keyCode}. */
	KeyBinding bindKey(final String name, final int keyCode) {
		KeyBinding key = this.keyBinding(name);
		this.setKeyCode(key, keyCode);
		return key;
	}

	void unbindKey(final KeyBinding key) {
		this.setKeyCode(key, key.getKeyCodeDefault());
	}

	private void setKeyCode(final KeyBinding key, final int keyCode) {
		this.runOnClient(client -> {
			key.setKeyCode(keyCode);
			KeyBinding.resetKeyBindingArrayAndHash();
		});
	}

	/** Presses and releases {@code key} once, as the game does for a key press event, then waits a tick. */
	void pressKey(final KeyBinding key) {
		this.runOnClient(client -> KeyBinding.onTick(key.getKeyCode()));
		this.waitTick();
	}

	void setScreen(final Supplier<GuiScreen> screen) {
		this.runOnClient(client -> client.displayGuiScreen(screen.get()));
		this.waitTick();
	}

	/** Moves the mouse cursor, given in the scaled coordinates screens use, from the top left corner. */
	void moveCursor(final int scaledX, final int scaledY) {
		this.runOnClient(client -> {
			int factor = new ScaledResolution(client).getScaleFactor();
			Mouse.setCursorPosition(scaledX * factor, client.displayHeight - 1 - scaledY * factor);
		});
	}

	/** Switches the game's language the way the language screen does. */
	void switchLanguage(final String code) {
		this.runOnClient(client -> {
			LanguageManager languages = client.getLanguageManager();
			Language language = null;
			for (Language candidate : languages.getLanguages()) {
				if (candidate.getLanguageCode().equals(code)) {
					language = candidate;
				}
			}
			check(language != null, "the language " + code + " should be available");
			languages.setCurrentLanguage(language);
			client.gameSettings.language = code;
			client.refreshResources();
			client.fontRendererObj.setUnicodeFlag(languages.isCurrentLocaleUnicode() || client.gameSettings.forceUnicodeFont);
			client.fontRendererObj.setBidiFlag(languages.isCurrentLanguageBidirectional());
		});
	}

	/** Sends {@code message} as if the player had typed it in the chat; one with a slash is a command. */
	void sendChat(final String message) {
		this.runOnClient(client -> client.thePlayer.sendChatMessage(message));
	}

	/** Runs {@code action} on the integrated server's thread and waits for it. */
	void runOnServer(final Consumer<MinecraftServer> action) {
		this.computeOnServer(server -> {
			action.accept(server);
			return null;
		});
	}

	/** Runs {@code function} on the integrated server's thread and returns its result. */
	<T> T computeOnServer(final Function<MinecraftServer, T> function) {
		MinecraftServer server = this.computeOnClient(Minecraft::getIntegratedServer);
		check(server != null, "there is no integrated server");
		FutureTask<T> future = new FutureTask<>(() -> {
			T result = function.apply(server);
			// The server would hurry to make up for the time that this took, and the client could not follow.
			Internals.set(server, MinecraftServer.class, "currentTime", MinecraftServer.getCurrentTimeMillis());
			return result;
		});
		server.addScheduledTask(future);
		return await(future, "server task");
	}

	/** Joins the server at {@code address} as the server list does, and waits until the player stands in its world. */
	void joinServer(final String address) {
		this.runOnClient(client -> client.displayGuiScreen(new GuiConnecting(new GuiMainMenu(), client,
				new ServerData("test", address, false))));
		this.waitFor("the player to stand in the world of " + address, client -> {
			check(!(client.currentScreen instanceof GuiDisconnected), "the server refused the player");
			// A player who arrives before the ground sinks into it for a moment, until the server puts them back.
			return client.thePlayer != null && client.theWorld != null && client.currentScreen == null
					&& client.thePlayer.onGround && client.theWorld.isAirBlock(new BlockPos(client.thePlayer));
		});
	}

	/** Leaves a server as the pause menu's "Disconnect" button does. */
	void leaveServer() {
		this.runOnClient(client -> {
			client.theWorld.sendQuittingDisconnectingPacket();
			client.loadWorld(null);
			client.displayGuiScreen(new GuiMainMenu());
		});
		this.waitFor("the title screen", client -> client.theWorld == null && client.currentScreen instanceof GuiMainMenu);
	}

	/** Runs {@code command} as the integrated server, with every permission, and checks that it succeeded. */
	void runCommand(final String command) {
		int result = this.computeOnServer(server -> server.getCommandManager().executeCommand(server, command));
		LOGGER.info("Ran /{}: {}", command, result);
		check(result > 0, "the command /" + command + " should succeed");
	}

	/** Creates a new superflat survival world where nothing happens by itself, and waits until the player stands in it. */
	void createWorld() {
		this.createWorld(new WorldSettings(0L, WorldSettings.GameType.SURVIVAL, false, false, WorldType.FLAT));
		this.waitFor("the player on the ground", client -> client.thePlayer.onGround);
		this.runCommand("gamerule doMobSpawning false");
		// Slimes and others may have come before that.
		this.runOnServer(server -> new ArrayList<>(server.worldServerForDimension(0).loadedEntityList).stream()
				.filter(entity -> entity instanceof EntityLiving).forEach(Entity::setDead));
		this.runCommand("gamerule doDaylightCycle false");
		this.runCommand("weather clear 1000000");
	}

	/** Creates a new world and waits until the player is in it. */
	void createWorld(final WorldSettings settings) {
		String name = "version-test-" + ++this.worldCount;
		this.runOnClient(client -> client.launchIntegratedServer(name, name, settings));
		this.waitForPlayer(name);
	}

	/**
	 * Opens the last world again, and leaves it before if that did not happen yet. The client only goes on once the
	 * server has sent the player's world and inventory, as on a slow computer, so it handles these before anything the
	 * network threads reported.
	 */
	void reopenWorld() {
		if (this.computeOnClient(client -> client.theWorld != null)) {
			this.leaveWorld();
		}
		String name = "version-test-" + this.worldCount;
		this.runOnClient(client -> {
			client.launchIntegratedServer(name, name, null);
			long deadline = now() + TIMEOUT_MILLIS;
			while (client.getIntegratedServer().getConfigurationManager().getCurrentPlayerCount() == 0) {
				check(now() < deadline, "the player should join world " + name);
				sleep(SERVER_POLL_MILLIS);
			}
			sleep(PACKETS_MILLIS);
		});
		this.waitForPlayer(name);
		this.waitFor("the player on the ground", client -> client.thePlayer.onGround || client.thePlayer.isSpectator());
	}

	private void waitForPlayer(final String world) {
		this.waitFor("the player to be in world " + world, client -> client.thePlayer != null && client.theWorld != null
				&& client.currentScreen == null);
	}

	private static void sleep(final long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException e) {
			throw new AssertionError(e);
		}
	}

	/**
	 * Leaves the world like the pause menu's "Save and Quit to Title" button, but in a different order. The pause menu
	 * closes the connection first, and the integrated server then shuts itself down because its owner left; if it
	 * starts doing so before {@code loadWorld} asks it to stop, the task {@code loadWorld} queues on the server never
	 * runs and the client waits forever. So this stops reading packets, lets the client handle the ones it already
	 * read while the world still exists, stops the server with {@code loadWorld}, and only then closes the connection,
	 * which still reports the disconnect to mods.
	 */
	void leaveWorld() {
		this.runOnClient(client -> client.getNetHandler().getNetworkManager().disableAutoRead());
		this.waitForScheduledTasks();
		this.waitTick();
		this.waitForScheduledTasks();
		this.runOnClient(client -> {
			NetworkManager connection = client.getNetHandler().getNetworkManager();
			client.loadWorld(null);
			connection.closeChannel(new ChatComponentText("Quitting"));
			client.displayGuiScreen(new GuiMainMenu());
		});
		this.waitFor("the title screen", client -> client.theWorld == null && client.currentScreen instanceof GuiMainMenu);
	}

	/**
	 * Saves a screenshot to the {@code screenshots} folder of the game directory and returns its file. Hides vanilla's
	 * "Press E to open your inventory" hint first, which a new world shows over the top right corner.
	 */
	File takeScreenshot(final String name) {
		this.runOnClient(client -> client.guiAchievement.clearAchievements());
		this.waitForFrames(SCREENSHOT_DELAY_FRAMES);
		this.runOnClient(client -> ScreenShotHelper.saveScreenshot(client.mcDataDir, name + ".png", client.displayWidth,
				client.displayHeight, client.getFramebuffer()));
		File file = new File(new File(this.minecraft.mcDataDir, "screenshots"), name + ".png");
		check(file.isFile(), "the screenshot " + file + " should be saved");
		LOGGER.info("Saved screenshot {}", file);
		return file;
	}

	/** Like {@link #takeScreenshot(String)}, but never throws, for use while reporting a failure. */
	void tryTakeScreenshot(final String name) {
		try {
			this.takeScreenshot(name);
		} catch (Throwable e) {
			LOGGER.warn("Could not take screenshot {}", name, e);
		}
	}

	static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	private static <T> T await(final FutureTask<T> future, final String description) {
		try {
			return future.get(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
		} catch (ExecutionException e) {
			Throwable cause = e.getCause();
			if (cause instanceof RuntimeException) {
				throw (RuntimeException) cause;
			}
			if (cause instanceof Error) {
				throw (Error) cause;
			}
			throw new IllegalStateException(cause);
		} catch (InterruptedException | TimeoutException e) {
			logThreadDump();
			throw new AssertionError(description + " did not finish", e);
		}
	}

	/** Logs every thread's stack, to show where the game is stuck. */
	private static void logThreadDump() {
		StringBuilder dump = new StringBuilder("Thread dump:");
		for (Map.Entry<Thread, StackTraceElement[]> entry : Thread.getAllStackTraces().entrySet()) {
			dump.append("\n\"").append(entry.getKey().getName()).append("\" ").append(entry.getKey().getState());
			for (StackTraceElement element : entry.getValue()) {
				dump.append("\n\tat ").append(element);
			}
		}
		LOGGER.error(dump.toString());
	}
}
