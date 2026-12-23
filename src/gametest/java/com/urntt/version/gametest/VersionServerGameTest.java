package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.Scene;
import com.urntt.version.client.config.MultiplayerMode;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.Optional;
import net.minecraft.client.resources.I18n;

/** Joins real dedicated servers, with the mod and without it. */
final class VersionServerGameTest implements ClientGameTest {
	/** Far longer than a server on the same machine takes to answer. */
	private static final int SILENCE_TICKS = 40;

	@Override
	public void run(final ClientGameTestContext context) {
		File directory = context.computeOnClient(client -> client.mcDataDir);
		Settings.choose(context, Features.VELOCITY_CUTOFF, GameVersion.V26_4_1);
		try (DedicatedServer server = DedicatedServer.start(directory, "server-with-mod", true)) {
			checkServerWithMod(context, server);
			server.checkNoErrors();
		}
		try (DedicatedServer server = DedicatedServer.start(directory, "server-without-mod", false)) {
			checkServerWithoutMod(context, server);
			server.checkNoErrors();
		}
		Settings.choose(context, Features.VELOCITY_CUTOFF, GameVersion.VANILLA);
	}

	/** The server's versions apply, follow its changes, and can be declined; only operators change them. */
	private static void checkServerWithMod(final ClientGameTestContext context, final DedicatedServer server) {
		check(rules(server).contains("\"velocity_cutoff\": \"1.8.9\""), "a new server should start with vanilla's behavior, was "
				+ rules(server));
		context.joinServer(server.address());
		waitForSuggestions(context, Choices.VANILLA);
		check(scene(context).equals(Scene.multiplayer(server.address())), "the scene should be the server, was " + scene(context));
		JumpHeight.check(context, JumpHeight.IN_1_8_9, "on a server that suggests 1.8.9");

		server.run("version set velocity_cutoff 26.4.1", "Velocity Cutoff now follows 26.4.1 on this server");
		Choices changed = Choices.VANILLA.with(Features.VELOCITY_CUTOFF, GameVersion.V26_4_1);
		waitForSuggestions(context, changed);
		JumpHeight.check(context, JumpHeight.IN_26_4_1, "on a server that suggests 26.4.1");
		check(rules(server).contains("\"velocity_cutoff\": \"26.4.1\""), "the change should be saved, but the file was "
				+ rules(server));

		Settings.choose(context, Features.VELOCITY_CUTOFF, GameVersion.V1_8_9);
		Settings.configure(context, config -> config.setFollowServer(Features.VELOCITY_CUTOFF, false));
		JumpHeight.check(context, JumpHeight.IN_1_8_9, "after declining the server's suggestion");
		Settings.configure(context, config -> config.setFollowServer(Features.VELOCITY_CUTOFF, true));
		Settings.choose(context, Features.VELOCITY_CUTOFF, GameVersion.V26_4_1);

		checkCommand(context, server, changed);

		context.leaveServer();
		context.waitFor("the controller to see the disconnect",
				client -> ClientProxy.controller().scene().kind() == Scene.Kind.NONE);
		check(suggestions(context).equals(Optional.empty()), "leaving the server should end its suggestions");
	}

	private static void checkCommand(final ClientGameTestContext context, final DedicatedServer server, final Choices before) {
		try (ChatRecorder chat = new ChatRecorder()) {
			context.sendChat("/version rules");
			String entry = I18n.format("commands.version.rules.entry", I18n.format(Features.VELOCITY_CUTOFF.nameKey()), "26.4.1");
			context.waitFor("the rules in the chat", client -> chat.contains(entry));
			check(chat.contains(I18n.format("commands.version.rules.header")), "the rules should have a header, but the chat was "
					+ chat);

			context.sendChat("/version preset 1.7.10");
			context.waitFor("the refusal in the chat", client -> chat.contains(I18n.format("commands.generic.permission")));
			check(suggestions(context).equals(Optional.of(before)), "a player should not change the server's versions");

			String player = context.computeOnClient(client -> client.thePlayer.getName());
			server.run("op " + player, "Opped " + player);
			context.sendChat("/version preset 1.7.10");
			waitForSuggestions(context, Choices.preset(GameVersion.V1_7_10));
			context.waitFor("the reply in the chat",
					client -> chat.contains(I18n.format("commands.version.preset.success", "1.7.10")));

			context.runOnClient(client -> chat.clear());
			server.run("version set mining_fatigue 26.4.1", "Mining Fatigue now follows 26.4.1 on this server");
			String success = I18n.format("commands.version.set.success", I18n.format(Features.MINING_FATIGUE.nameKey()), "26.4.1");
			context.waitFor("the console's change in an operator's chat",
					client -> chat.contains(I18n.format("chat.type.admin", "Server", success)));
			server.run("version set mining_fatigue 1.12.2", "Mining Fatigue has no version 1.12.2");
			server.run("version set velocity_cutoff 1.7.10", "Velocity Cutoff has no version 1.7.10");
			server.run("version preset 1.12.2", "There is no preset for version 1.12.2");
			server.run("version set mining_fatigue", "Usage: /version <rules | set <feature> <version>");

			write(server, "{\"features\": {\"mining_fatigue\": \"1.7.10\"}}");
			server.run("version reload", "Reloaded the server's versions");
			waitForSuggestions(context, Choices.VANILLA.with(Features.MINING_FATIGUE, GameVersion.V1_7_10));
		}
	}

	/** Without the mod on the server, the multiplayer mode decides whether the player's own versions apply. */
	private static void checkServerWithoutMod(final ClientGameTestContext context, final DedicatedServer server) {
		context.joinServer(server.address());
		context.waitFor("the controller to see the server",
				client -> ClientProxy.controller().scene().kind() == Scene.Kind.MULTIPLAYER);
		context.waitTicks(SILENCE_TICKS);
		check(!server.rulesFile().toFile().exists(), "the server should not have the mod");
		check(suggestions(context).equals(Optional.empty()), "a server without the mod should suggest nothing");
		check(context.computeOnClient(client -> ClientProxy.controller().isLimited()), "the server should be ruled out by default");
		JumpHeight.check(context, JumpHeight.IN_1_8_9, "on a server without the mod by default");

		Settings.configure(context, config -> {
			config.setMultiplayerMode(MultiplayerMode.WHITELIST);
			config.setServers(Collections.singletonList("127.0.0.1"));
		});
		JumpHeight.check(context, JumpHeight.IN_26_4_1, "on a whitelisted server");
		Settings.configure(context, config -> {
			config.setMultiplayerMode(MultiplayerMode.DISABLED);
			config.setServers(Collections.<String>emptyList());
		});
		context.leaveServer();
	}

	private static void waitForSuggestions(final ClientGameTestContext context, final Choices expected) {
		context.waitFor("the suggestions " + expected, client -> ClientProxy.controller().suggestions().equals(Optional.of(expected)));
		LOGGER.info("The server suggests {}", expected);
	}

	private static Optional<Choices> suggestions(final ClientGameTestContext context) {
		return context.computeOnClient(client -> ClientProxy.controller().suggestions());
	}

	private static Scene scene(final ClientGameTestContext context) {
		return context.computeOnClient(client -> ClientProxy.controller().scene());
	}

	private static String rules(final DedicatedServer server) {
		try {
			return new String(Files.readAllBytes(server.rulesFile()), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void write(final DedicatedServer server, final String rules) {
		try {
			Files.write(server.rulesFile(), rules.getBytes(StandardCharsets.UTF_8));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
