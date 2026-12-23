package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.VersionMod;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

/** Checks that Forge loads the mod with its metadata, and that the tests can measure the game exactly. */
final class VersionClientGameTest implements ClientGameTest {
	/** The highest a player jumps in vanilla 1.8.9, where the vertical speed becomes 0 below 0.005 blocks per tick. */
	private static final double JUMP_HEIGHT_1_8_9 = 1.24919;
	private static final double PRECISION = 1.0E-5;
	/** Longer than a jump, which takes 12 ticks. */
	private static final int JUMP_TICKS = 20;

	@Override
	public void run(final ClientGameTestContext context) {
		checkMetadata();
		context.createWorld();
		checkJumpHeight(context);
		context.takeScreenshot("version-world");
		context.leaveWorld();
	}

	private static void checkMetadata() {
		ModContainer mod = Loader.instance().getIndexedModList().get(VersionMod.MOD_ID);
		check(mod != null, "Forge should have loaded the mod");
		LOGGER.info("Loaded {} {}: {}", mod.getName(), mod.getVersion(), mod.getMetadata().description);
		check(mod.getVersion().endsWith("+" + Loader.MC_VERSION), "the mod's version should name the Minecraft version, but is "
				+ mod.getVersion());
		check(mod.getVersion().equals(mod.getMetadata().version), "mcmod.info and version.properties should name the same version");
	}

	private static void checkJumpHeight(final ClientGameTestContext context) {
		double ground = context.computeOnClient(client -> client.thePlayer.posY);
		double highest = ground;
		context.holdKey(settings -> settings.keyBindJump);
		for (int tick = 0; tick < JUMP_TICKS; tick++) {
			context.waitTick();
			context.releaseKey(settings -> settings.keyBindJump);
			highest = Math.max(highest, context.computeOnClient(client -> client.thePlayer.posY));
		}
		LOGGER.info("Highest jump: {} blocks", highest - ground);
		check(Math.abs(highest - ground - JUMP_HEIGHT_1_8_9) < PRECISION, "the highest jump should be " + JUMP_HEIGHT_1_8_9
				+ " blocks, but was " + (highest - ground));
	}
}
