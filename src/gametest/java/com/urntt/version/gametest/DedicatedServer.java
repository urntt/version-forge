package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.google.common.io.Files;
import com.urntt.version.VersionMod;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.lang.management.ManagementFactory;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.regex.Pattern;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.fml.common.Loader;

/**
 * A real dedicated server with a superflat world where nothing happens by itself. It runs in a process of its own,
 * because the game's classes in the client process lack those of the dedicated server, and is launched from the same
 * class path, or from Mojang's jar for a newer version. Its log goes to {@code server.log} in its directory.
 */
final class DedicatedServer implements AutoCloseable {
	private static final long START_TIMEOUT_MILLIS = TimeUnit.MINUTES.toMillis(3);
	private static final long REPLY_TIMEOUT_MILLIS = TimeUnit.SECONDS.toMillis(30);
	private static final long STOP_TIMEOUT_SECONDS = 60;
	/** The Java that runs this game, and the memory for a server. */
	private static final String JAVA = new File(System.getProperty("java.home"), "bin/java").getPath();
	private static final String MEMORY = "-Xmx1G";
	private static final Pattern ERROR = Pattern.compile("\\[Server thread/(ERROR|FATAL)]");
	/** How the development launcher that Loom uses is told what to launch. */
	private static final String LAUNCHER = "net.fabricmc.devlaunchinjector.Main";
	private static final String LAUNCHER_CONFIG = "fabric.dli.config";
	private static final String LAUNCHER_MAIN = "fabric.dli.main";

	private final File directory;
	private final int port;
	private final Process process;
	private final PrintStream console;
	/** What the server has printed, one entry for each line; guarded by itself. */
	private final List<String> output = new ArrayList<>();

	private DedicatedServer(final File directory, final int port, final Process process) {
		this.directory = directory;
		this.port = port;
		this.process = process;
		this.console = new PrintStream(process.getOutputStream(), true);
	}

	/**
	 * Starts a server of this version and waits until players can join.
	 *
	 * @param name    names the server's directory in the game directory
	 * @param withMod whether the server has this mod
	 */
	static DedicatedServer start(final File gameDirectory, final String name, final boolean withMod) {
		return start(gameDirectory, name, directory -> command(directory, withMod));
	}

	/**
	 * Starts the server in {@code jar} and waits until players can join.
	 *
	 * @param name names the server's directory in the game directory
	 */
	static DedicatedServer start(final File gameDirectory, final String name, final File jar) {
		return start(gameDirectory, name, directory -> Arrays.asList(JAVA, MEMORY, "-jar", jar.getAbsolutePath(), "nogui"));
	}

	/** @param command makes the command that starts the server in its directory */
	private static DedicatedServer start(final File gameDirectory, final String name, final Function<File, List<String>> command) {
		File directory = new File(gameDirectory, name);
		try {
			int port = freePort();
			check(directory.mkdirs(), "the server's directory should be new");
			write(new File(directory, "eula.txt"), "eula=true");
			write(new File(directory, "server.properties"), "server-ip=127.0.0.1", "server-port=" + port, "online-mode=false",
					"level-type=FLAT", "generate-structures=false", "spawn-monsters=false", "spawn-animals=false",
					"spawn-npcs=false", "view-distance=4", "spawn-protection=0");
			ProcessBuilder builder = new ProcessBuilder(command.apply(directory)).directory(directory).redirectErrorStream(true);
			DedicatedServer server = new DedicatedServer(directory, port, builder.start());
			server.readOutput();
			server.waitForOutput("Done (", 0, START_TIMEOUT_MILLIS);
			// Forge lets players in only after that, and before the first tick, in which the server runs commands.
			server.run("list", "There are 0");
			LOGGER.info("Started the server {} on port {}", name, port);
			return server;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static List<String> command(final File directory, final boolean withMod) {
		String classPath = System.getProperty("java.class.path");
		File launcherConfig = new File(launcherProperty(LAUNCHER_CONFIG));
		if (!withMod) {
			// Without the mod's own classes, which Loom's configuration also names the mixins of.
			String mod = Loader.instance().getIndexedModList().get(VersionMod.MOD_ID).getSource().getAbsolutePath();
			List<String> entries = new ArrayList<>(Arrays.asList(classPath.split(File.pathSeparator)));
			check(entries.remove(mod), "the class path should have contained the mod at " + mod);
			classPath = String.join(File.pathSeparator, entries);
			File withoutMixins = new File(directory, "launch.cfg");
			try {
				Files.write(Files.toString(launcherConfig, StandardCharsets.UTF_8).replaceAll("\t--mixin\n\t[^\n]*\n", ""),
						withoutMixins, StandardCharsets.UTF_8);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			launcherConfig = withoutMixins;
		}
		return new ArrayList<>(Arrays.asList(JAVA, MEMORY,
				"-Dfile.encoding=" + StandardCharsets.UTF_8, "-cp", classPath,
				"-D" + LAUNCHER_CONFIG + "=" + launcherConfig.getAbsolutePath(), "-Dfabric.dli.env=server",
				"-D" + LAUNCHER_MAIN + "=" + launcherProperty(LAUNCHER_MAIN), LAUNCHER,
				"--tweakClass", "org.spongepowered.asm.launch.MixinTweaker", "nogui"));
	}

	/** A property this process was started with; the launcher removes it from the system properties. */
	private static String launcherProperty(final String name) {
		String prefix = "-D" + name + "=";
		for (String argument : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
			if (argument.startsWith(prefix)) {
				return argument.substring(prefix.length());
			}
		}
		throw new AssertionError("this process was started without " + prefix);
	}

	/** The address players join. */
	String address() {
		return "127.0.0.1:" + this.port;
	}

	/** The server's settings file of this mod. */
	Path rulesFile() {
		return this.directory.toPath().resolve("config").resolve(VersionMod.MOD_ID + "-server.json");
	}

	/** Enters {@code command} in the server's console, waits until it prints {@code reply}, and returns that line. */
	String run(final String command, final String reply) {
		int before;
		synchronized (this.output) {
			before = this.output.size();
		}
		this.console.println(command);
		String line = this.waitForOutput(reply, before, REPLY_TIMEOUT_MILLIS);
		LOGGER.info("The server replied to {}: {}", command, line);
		return line;
	}

	/** Waits for a line that contains {@code text}, from the line {@code from} on, and returns it. */
	private String waitForOutput(final String text, final int from, final long timeoutMillis) {
		long deadline = ClientGameTestContext.now() + timeoutMillis;
		int next = from;
		synchronized (this.output) {
			while (true) {
				for (; next < this.output.size(); next++) {
					if (this.output.get(next).contains(text)) {
						return this.output.get(next);
					}
				}
				long remaining = deadline - ClientGameTestContext.now();
				if (remaining <= 0 || !this.process.isAlive()) {
					throw new AssertionError("the server did not print \"" + text + "\", its last lines were:\n"
							+ String.join("\n", this.output.subList(Math.max(from, this.output.size() - 60), this.output.size())));
				}
				try {
					this.output.wait(Math.min(remaining, 1000));
				} catch (InterruptedException e) {
					throw new AssertionError(e);
				}
			}
		}
	}

	private void readOutput() {
		Thread thread = new Thread(() -> {
			try (BufferedReader reader = new BufferedReader(
					new InputStreamReader(this.process.getInputStream(), StandardCharsets.UTF_8));
					PrintStream log = new PrintStream(new File(this.directory, "server.log"), "UTF-8")) {
				String line;
				while ((line = reader.readLine()) != null) {
					// The console shows the codes of formatted text, also in vanilla's messages.
					line = EnumChatFormatting.getTextWithoutFormattingCodes(line);
					log.println(line);
					synchronized (this.output) {
						this.output.add(line);
						this.output.notifyAll();
					}
				}
			} catch (IOException e) {
				LOGGER.warn("Stopped reading the server's output", e);
			}
		}, "version test server output");
		thread.setDaemon(true);
		thread.start();
		// The game may exit without closing the server, for example when a test fails.
		Runtime.getRuntime().addShutdownHook(new Thread(this.process::destroyForcibly));
	}

	/** Fails if the server's thread logged an error: vanilla goes on after a player's tick or a packet has failed. */
	void checkNoErrors() {
		synchronized (this.output) {
			for (int i = 0; i < this.output.size(); i++) {
				if (ERROR.matcher(this.output.get(i)).find()) {
					throw new AssertionError("the server logged an error:\n"
							+ String.join("\n", this.output.subList(i, Math.min(i + 40, this.output.size()))));
				}
			}
		}
	}

	@Override
	public void close() {
		this.console.println("stop");
		try {
			if (!this.process.waitFor(STOP_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
				this.process.destroyForcibly();
				throw new AssertionError("the server did not stop");
			}
		} catch (InterruptedException e) {
			throw new AssertionError(e);
		}
	}

	private static void write(final File file, final String... lines) throws IOException {
		Files.write(String.join("\n", lines) + "\n", file, StandardCharsets.UTF_8);
	}

	private static int freePort() throws IOException {
		try (ServerSocket socket = new ServerSocket(0)) {
			return socket.getLocalPort();
		}
	}
}
