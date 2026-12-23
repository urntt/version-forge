package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.Scene;
import com.urntt.version.client.config.MultiplayerMode;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gamerule.NewerGameRule;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.init.Blocks;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Joins real dedicated servers, with the mod and without it. */
final class VersionServerGameTest implements ClientGameTest {
	/** Far longer than a server on the same machine takes to answer. */
	private static final int SILENCE_TICKS = 40;
	/** Enough for the server's answer to a hit, and too few for the target to recover from it. */
	private static final int ANSWER_TICKS = 3;
	private static final int BLOCK_TICKS = 10;
	private static final double JUMP_AHEAD = 12.0;
	private static final long NIGHT = 18000L;
	private static final long TICKS_PER_DAY = 24000L;
	/** What a bed's metadata adds to its direction for the half with the pillow. */
	private static final int BED_HEAD = 8;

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
		checkSwordBlocking(context, server);
		checkMovementRule(context, server);
		checkSleepingRule(context, server);
		checkOtherServerOfProxy(context, server);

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
			waitForSuggestions(context, suggested(Choices.preset(GameVersion.V1_7_10)));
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

	/** The sword blocks for whoever's version says so, and the server never blocks with one the client does not use. */
	private static void checkSwordBlocking(final ClientGameTestContext context, final DedicatedServer server) {
		Choices before = suggestions(context).get();
		server.run("replaceitem entity @a slot.hotbar.0 iron_sword", "Replaced slot 0 with 1 * [Iron Sword]");
		context.runOnClient(client -> client.thePlayer.inventory.currentItem = 0);
		context.waitFor("the sword", client -> client.thePlayer.getHeldItem() != null);
		checkBlocks(context, "with 1.8.9's rule on both sides", true, true);

		Settings.configure(context, config -> config.setFollowServer(Features.SWORD_BLOCK, false));
		Settings.choose(context, Features.SWORD_BLOCK, GameVersion.V26_4_1);
		checkBlocks(context, "with 26.4.1's on the client only", false, false);

		server.run("version set sword_block 26.4.1", "Sword Blocking now follows 26.4.1 on this server");
		Choices blockless = before.with(Features.SWORD_BLOCK, GameVersion.V26_4_1);
		waitForSuggestions(context, blockless);
		checkBlocks(context, "with 26.4.1's on both sides", false, false);
		Settings.choose(context, Features.SWORD_BLOCK, GameVersion.V1_8_9);
		checkBlocks(context, "with 26.4.1's on the server only", true, false);

		server.run("version set sword_block 1.8.9", "Sword Blocking now follows 1.8.9 on this server");
		waitForSuggestions(context, before);
		Settings.configure(context, config -> config.setFollowServer(Features.SWORD_BLOCK, true));
		server.run("clear @a", "Cleared the inventory");
	}

	/** Uses the held sword and lets it go. A player's own client only learns from the server that the server sees them use an item. */
	private static void checkBlocks(final ClientGameTestContext context, final String when, final boolean onClient, final boolean onServer) {
		context.runOnClient(client -> client.playerController.sendUseItem(client.thePlayer, client.theWorld, client.thePlayer.getHeldItem()));
		context.holdKey(settings -> settings.keyBindUseItem);
		int ticks = 0;
		for (int i = 0; i < BLOCK_TICKS; i++) {
			context.waitTick();
			ticks += context.computeOnClient(client -> client.thePlayer.isBlocking()) ? 1 : 0;
		}
		boolean blocksOnServer = context.computeOnClient(client -> client.thePlayer.isEating());
		context.releaseKey(settings -> settings.keyBindUseItem);
		context.waitTicks(BLOCK_TICKS);
		LOGGER.info("Using a sword {}, the player blocks for themselves in {} of {} ticks, for the server: {}", when, ticks, BLOCK_TICKS,
				blocksOnServer);
		check(ticks == (onClient ? BLOCK_TICKS : 0) && blocksOnServer == onServer, "using a sword " + when + " should block for the player: "
				+ onClient + ", for the server: " + onServer + ", was in " + ticks + " of " + BLOCK_TICKS + " ticks, " + blocksOnServer);
	}

	/** A server puts back a player who moved 12 blocks at once, unless its rule turns that check off. */
	private static void checkMovementRule(final ClientGameTestContext context, final DedicatedServer server) {
		double refused = jumpAhead(context);
		setRule(server, NewerGameRule.DISABLE_PLAYER_MOVEMENT_CHECK, true);
		double allowed = jumpAhead(context);
		setRule(server, NewerGameRule.DISABLE_PLAYER_MOVEMENT_CHECK, false);
		LOGGER.info("After {} blocks at once, a player is {} blocks further, and {} without the check", JUMP_AHEAD, refused, allowed);
		check(refused < 1.0 && allowed == JUMP_AHEAD, "the server should only allow the jump without its check, but the player got "
				+ refused + " and " + allowed + " blocks far");
	}

	/** Moves the player at once, and returns how far they are from there after the server has answered. */
	private static double jumpAhead(final ClientGameTestContext context) {
		double before = context.computeOnClient(client -> client.thePlayer.posX);
		context.runOnClient(client -> client.thePlayer.setPosition(before + JUMP_AHEAD, client.thePlayer.posY, client.thePlayer.posZ));
		context.waitTicks(SILENCE_TICKS);
		return context.computeOnClient(client -> client.thePlayer.posX) - before;
	}

	/** Who goes to bed sees above the hotbar that the night will be skipped, once a percentage is set. */
	private static void checkSleepingRule(final ClientGameTestContext context, final DedicatedServer server) {
		BlockPos foot = context.computeOnClient(client -> new BlockPos(client.thePlayer).east());
		BlockPos head = foot.east();
		setRule(server, NewerGameRule.PLAYERS_SLEEPING_PERCENTAGE, 50);
		server.run("time set " + NIGHT, "Set the time to " + NIGHT);
		int facingEast = EnumFacing.EAST.getHorizontalIndex();
		server.run(String.format("setblock %d %d %d bed %d", foot.getX(), foot.getY(), foot.getZ(), facingEast), "Block placed");
		server.run(String.format("setblock %d %d %d bed %d", head.getX(), head.getY(), head.getZ(), facingEast + BED_HEAD), "Block placed");
		try (ChatRecorder chat = new ChatRecorder()) {
			context.waitFor("the bed", client -> client.theWorld.getBlockState(head).getBlock() == Blocks.bed
					&& isNight(client.theWorld));
			context.runOnClient(client -> client.playerController.onPlayerRightClick(client.thePlayer, client.theWorld, null, head,
					EnumFacing.UP, new Vec3(head.getX() + 0.5, head.getY() + 0.5, head.getZ() + 0.5)));
			context.waitFor("the message above the hotbar", client -> chat.contains("Sleeping through this night"));
		}
		context.waitFor("the morning", client -> !isNight(client.theWorld) && client.currentScreen == null);
		setRule(server, NewerGameRule.PLAYERS_SLEEPING_PERCENTAGE, NewerGameRule.EVERYONE);
	}

	/** Behind a proxy, the next server names itself on the same connection, and suggests nothing if it lacks the mod. */
	private static void checkOtherServerOfProxy(final ClientGameTestContext context, final DedicatedServer server) {
		check(suggestions(context).isPresent(), "the server should still suggest its versions");
		context.runOnClient(client -> {
			Channel channel = client.getNetHandler().getNetworkManager().channel();
			PacketBuffer name = new PacketBuffer(Unpooled.buffer()).writeString("another server");
			// As if the packet had just been read from the connection, on its own thread.
			channel.eventLoop().execute(() -> channel.pipeline().fireChannelRead(new S3FPacketCustomPayload("MC|Brand", name)));
		});
		context.waitFor("the suggestions to end", client -> !ClientProxy.controller().suggestions().isPresent());
		check(context.computeOnClient(client -> ClientProxy.controller().isLimited()), "the next server should be ruled out by default");
		server.run("version set mining_fatigue 26.4.1", "Mining Fatigue now follows 26.4.1 on this server");
		waitForSuggestions(context, Choices.VANILLA.with(Features.MINING_FATIGUE, GameVersion.V26_4_1));
	}

	private static boolean isNight(final World world) {
		return world.getWorldTime() % TICKS_PER_DAY >= NIGHT;
	}

	private static void setRule(final DedicatedServer server, final NewerGameRule rule, final Object value) {
		server.run("gamerule " + rule.id() + " " + value, "Game rule has been updated");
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
		checkOwnAttackSounds(context, server);
		context.leaveServer();
	}

	/** Nobody tells the client what its hits were, so it works that out itself. */
	private static void checkOwnAttackSounds(final ClientGameTestContext context, final DedicatedServer server) {
		String player = context.computeOnClient(client -> client.thePlayer.getName());
		// The server removes animals and monsters.
		server.run("execute " + player + " ~ ~ ~ summon VillagerGolem ~2 ~ ~ {NoAI:1b}", "successfully summoned");
		context.waitFor("the golem", client -> golem(client) != null);
		String silent = ownAttack(context, false);
		check(silent.isEmpty(), "1.8.9 has no attack sounds, was " + silent);
		Settings.choose(context, Features.ATTACK_SOUNDS, GameVersion.V26_4_1);
		// The golem can be hurt again 10 ticks after each hit.
		context.waitFor("the golem to recover", client -> golem(client).hurtResistantTime == 0);
		String first = ownAttack(context, false);
		context.waitFor("the server to hurt the golem", client -> golem(client).hurtResistantTime > 0);
		String second = ownAttack(context, false);
		context.waitFor("the golem to recover", client -> golem(client).hurtResistantTime == 0);
		String sprinting = ownAttack(context, true);
		LOGGER.info("On a server without the mod, the player's hits sound like \"{}\", right after it like \"{}\", and while sprinting "
				+ "like \"{}\"", first, second, sprinting);
		check(first.equals("strong") && second.equals("nodamage") && sprinting.equals("knockback strong"),
				"the player's own hits should sound like what they are, were \"" + first + "\", \"" + second + "\", and \"" + sprinting
						+ "\"");
		Settings.choose(context, Features.ATTACK_SOUNDS, GameVersion.VANILLA);
	}

	/** Lets the player hit the golem as a click does, and returns what is heard. */
	private static String ownAttack(final ClientGameTestContext context, final boolean sprinting) {
		PlayedSounds.take(context);
		context.runOnClient(client -> {
			client.thePlayer.setSprinting(sprinting);
			client.playerController.attackEntity(client.thePlayer, golem(client));
		});
		context.waitTicks(ANSWER_TICKS);
		return PlayedSounds.takeNames(context, "entity.player.attack.");
	}

	private static EntityIronGolem golem(final Minecraft client) {
		for (Object entity : client.theWorld.loadedEntityList) {
			if (entity instanceof EntityIronGolem) {
				return (EntityIronGolem) entity;
			}
		}
		return null;
	}

	private static void waitForSuggestions(final ClientGameTestContext context, final Choices expected) {
		context.waitFor("the suggestions " + expected, client -> ClientProxy.controller().suggestions().equals(Optional.of(expected)));
		LOGGER.info("The server suggests {}", expected);
	}

	/** What of {@code choices} a server suggests: it leaves what only clients show to them. */
	private static Choices suggested(final Choices choices) {
		Map<Feature, GameVersion> versions = new HashMap<>();
		for (Feature feature : Features.ALL) {
			if (feature.kind().isSuggested()) {
				versions.put(feature, choices.get(feature));
			}
		}
		return Choices.of(versions);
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
