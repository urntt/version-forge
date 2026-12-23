package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;

/** Measures the features about blocks. */
final class VersionBlocksGameTest implements ClientGameTest {
	/** The share of the breaking speed that is left with Mining Fatigue I to V. */
	private static final double[] FATIGUE_1_7_10 = {0.8, 0.6, 0.4, 0.2, 0.0};
	private static final double[] FATIGUE_1_8_9 = {0.3, 0.09, 0.0027, 0.00081, 0.00081};
	private static final double[] FATIGUE_26_4_1 = {0.3, 0.09, 0.027, 0.0081, 0.00243};
	private static final double PRECISION = 1.0E-6;
	private static final int EFFECT_TICKS = 1000;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		checkMiningFatigue(context, GameVersion.V1_7_10, FATIGUE_1_7_10);
		checkMiningFatigue(context, GameVersion.V1_8_9, FATIGUE_1_8_9);
		checkMiningFatigue(context, GameVersion.V26_4_1, FATIGUE_26_4_1);
		Settings.choose(context, Features.MINING_FATIGUE, GameVersion.VANILLA);
		context.leaveWorld();
	}

	/** The client and the server have to agree on the speed, because the server checks how far a block was broken. */
	private static void checkMiningFatigue(final ClientGameTestContext context, final GameVersion version, final double[] expected) {
		Settings.choose(context, Features.MINING_FATIGUE, version);
		for (int amplifier = 0; amplifier < expected.length; amplifier++) {
			int level = amplifier;
			double client = context.computeOnClient(game -> speedLeft(game.thePlayer, level));
			double server = context.computeOnServer(
					game -> speedLeft(game.getConfigurationManager().getPlayerList().get(0), level));
			LOGGER.info("Mining Fatigue {} in {} leaves {} on the client and {} on the server", level + 1, version.id(), client,
					server);
			check(Math.abs(client - expected[level]) < PRECISION && Math.abs(server - expected[level]) < PRECISION,
					"Mining Fatigue " + (level + 1) + " in " + version.id() + " should leave " + expected[level]
							+ " of the speed, but left " + client + " on the client and " + server + " on the server");
		}
	}

	private static double speedLeft(final EntityPlayer player, final int amplifier) {
		BlockPos pos = new BlockPos(player).down();
		player.removePotionEffect(Potion.digSlowdown.id);
		double normal = player.getBreakSpeed(Blocks.dirt.getDefaultState(), pos);
		player.addPotionEffect(new PotionEffect(Potion.digSlowdown.id, EFFECT_TICKS, amplifier));
		double slowed = player.getBreakSpeed(Blocks.dirt.getDefaultState(), pos);
		player.removePotionEffect(Potion.digSlowdown.id);
		return slowed / normal;
	}
}
