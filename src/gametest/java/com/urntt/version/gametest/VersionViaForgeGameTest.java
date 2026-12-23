package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.Scene;
import com.urntt.version.client.compat.ViaForgeBridge;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.io.File;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetworkManager;
import net.minecraft.util.Vec3;
import net.minecraftforge.fml.common.Loader;

/**
 * With ViaForge, what servers of other versions expect of a player acts as their suggestion. The test joins Mojang's server
 * of a newer version, which the build downloads for {@code -PviaForgeRuntime=true}. Without ViaForge, it only checks that
 * no connection counts as translated.
 */
final class VersionViaForgeGameTest implements ClientGameTest {
	/** The system property with the path of the newer server, which the build sets. */
	private static final String SERVER_PROPERTY = "version.gametest.newerServer";
	/** The newer server's version, in ViaForge's list, and its protocol version. */
	private static final String SERVER_VERSION = "1.16.4-1.16.5";
	private static final int SERVER_PROTOCOL = 754;
	private static final String OWN_VERSION = "1.8.x";
	private static final int SETTLE_TICKS = 20;
	private static final int SNEAK_TICKS = 60;
	/** How many blocks ahead of the player the low ceiling begins, and where it ends. */
	private static final int CEILING_START = 2;
	private static final int CEILING_END = 12;
	private static final Pattern POSITION = Pattern.compile("\\[(-?[0-9.]+)d, (-?[0-9.]+)d, (-?[0-9.]+)d]");

	@Override
	public void run(final ClientGameTestContext context) {
		if (!Loader.isModLoaded(ViaForgeBridge.MOD_ID)) {
			OptionalInt protocol = ViaForgeBridge.translatedProtocol(new NetworkManager(EnumPacketDirection.CLIENTBOUND));
			check(!protocol.isPresent(), "without ViaForge, no connection should be translated, was " + protocol);
			return;
		}
		checkVersions();
		File directory = context.computeOnClient(client -> client.mcDataDir);
		String jar = System.getProperty(SERVER_PROPERTY);
		check(jar != null && new File(jar).isFile(), "the newer server should have been downloaded, was " + jar);
		context.runOnClient(client -> ViaForgeConnections.chooseVersion(SERVER_VERSION));
		try (DedicatedServer server = DedicatedServer.start(directory, "server-newer", new File(jar))) {
			checkNewerServer(context, server);
			server.checkNoErrors();
		}
		context.runOnClient(client -> ViaForgeConnections.chooseVersion(OWN_VERSION));
	}

	/** The numbers of versions before 1.7 are not in order with those of the later ones. */
	private static void checkVersions() {
		expectProtocol(null, OptionalInt.empty());
		expectProtocol("1.6.4", OptionalInt.of(4));
		expectProtocol("1.7.2-1.7.5", OptionalInt.of(4));
		expectProtocol("1.7.6-1.7.10", OptionalInt.of(5));
		expectProtocol(OWN_VERSION, OptionalInt.empty());
		expectProtocol("1.9", OptionalInt.of(107));
		expectProtocol(SERVER_VERSION, OptionalInt.of(SERVER_PROTOCOL));
		expectProtocol("1.21.11", OptionalInt.of(774));
	}

	private static void expectProtocol(final String version, final OptionalInt expected) {
		OptionalInt protocol = ViaForgeConnections.protocolTakenFor(version);
		LOGGER.info("With ViaForge set to {}, a server counts as {}", version, protocol);
		check(protocol.equals(expected), "with ViaForge set to " + version + ", a server should count as " + expected + ", was " + protocol);
	}

	private static void checkNewerServer(final ClientGameTestContext context, final DedicatedServer server) {
		context.joinServer(server.address());
		context.waitTicks(SETTLE_TICKS);
		Scene scene = context.computeOnClient(client -> ClientProxy.controller().scene());
		check(scene.equals(Scene.translated(server.address(), SERVER_PROTOCOL)), "the scene should be the newer server, was " + scene);
		Choices expected = Choices.expectedAt(SERVER_PROTOCOL);
		Optional<Choices> suggestions = context.computeOnClient(client -> ClientProxy.controller().suggestions());
		check(suggestions.equals(Optional.of(expected)), "the server should suggest " + expected + ", was " + suggestions);
		check(expected.get(Features.VELOCITY_CUTOFF) == GameVersion.V26_4_1 && expected.get(Features.SPRINT_WALLS) == GameVersion.V1_8_9,
				"1.16.5 has the newer velocity cutoff, but not yet the newer rule for sprinting along walls");
		check(!context.computeOnClient(client -> ClientProxy.controller().isLimited()), "the multiplayer mode should not limit the server");
		JumpHeight.check(context, JumpHeight.IN_26_4_1, "on a server of 1.16.5");

		String player = context.computeOnClient(client -> client.thePlayer.getName());
		// A row of slabs in the upper halves of their blocks leaves 1.5 blocks below them, along the way south.
		Vec3 start = context.computeOnClient(client -> new Vec3(Math.floor(client.thePlayer.posX) + 0.5, client.thePlayer.posY,
				Math.floor(client.thePlayer.posZ) + 0.5));
		int x = (int) Math.floor(start.xCoord);
		int y = (int) start.yCoord + 1;
		int z = (int) Math.floor(start.zCoord);
		server.run(String.format("fill %d %d %d %d %d %d stone_slab[type=top]", x - 1, y, z + CEILING_START, x + 1, y, z + CEILING_END),
				"Successfully filled");
		sneakAhead(context, server, player, start, true);
		Settings.configure(context, config -> config.setFollowServer(Features.SNEAK_BOX, false));
		sneakAhead(context, server, player, start, false);
		Settings.configure(context, config -> config.setFollowServer(Features.SNEAK_BOX, true));
		context.leaveServer();
		context.waitFor("the controller to see the disconnect",
				client -> ClientProxy.controller().scene().kind() == Scene.Kind.NONE);
	}

	/** Sneaks towards the slabs; the newer server lets a player under them, as its own players. */
	private static void sneakAhead(final ClientGameTestContext context, final DedicatedServer server, final String player,
			final Vec3 start, final boolean fits) {
		server.run(String.format("tp %s %.1f %.1f %.1f 0 0", player, start.xCoord, start.yCoord, start.zCoord), "Teleported " + player);
		context.waitFor("the player to be back", client -> client.thePlayer.getDistanceSq(start.xCoord, start.yCoord, start.zCoord) < 0.01
				&& client.thePlayer.onGround);
		context.holdKey(settings -> settings.keyBindSneak);
		context.holdKey(settings -> settings.keyBindForward);
		context.waitTicks(SNEAK_TICKS);
		context.releaseKey(settings -> settings.keyBindForward);
		context.waitTicks(SETTLE_TICKS);
		double under = context.computeOnClient(client -> client.thePlayer.getEntityBoundingBox().maxZ) - Math.floor(start.zCoord) - CEILING_START;
		Matcher position = POSITION.matcher(server.run("data get entity " + player + " Pos", "has the following entity data"));
		check(position.find(), "the server should tell the player's position");
		double onServer = Double.parseDouble(position.group(3)) - Math.floor(start.zCoord) - CEILING_START
				+ context.computeOnClient(client -> client.thePlayer.width) / 2.0;
		LOGGER.info("Sneaking, the player got {} blocks under the slabs, and {} on the server", under, onServer);
		check(fits ? under > 1.0 : Math.abs(under) < 0.01, "the player should " + (fits ? "" : "not ") + "fit under the slabs, but got "
				+ under + " blocks under them");
		check(Math.abs(onServer - under) < 0.1, "the server should agree with the player, who is " + under + " blocks under the slabs, not "
				+ onServer);
		context.releaseKey(settings -> settings.keyBindSneak);
	}
}
