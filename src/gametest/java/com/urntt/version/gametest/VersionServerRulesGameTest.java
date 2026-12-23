package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** Measures the features that the server computes for players and mobs. */
final class VersionServerRulesGameTest implements ClientGameTest {
	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Settings.choose(context, Features.AIR_REFILL, GameVersion.V1_8_9);
		checkAir(context, "300 300, 99, 100");
		Settings.choose(context, Features.AIR_REFILL, GameVersion.V26_4_1);
		checkAir(context, "104 300, 99, 104");
		Settings.choose(context, Features.AIR_REFILL, GameVersion.VANILLA);
		context.leaveWorld();
	}

	/**
	 * The air of a pig after one tick on each side: above the water with 100 and with 298 of 300 before, and with 100 under
	 * water, without and with Water Breathing.
	 */
	private static void checkAir(final ClientGameTestContext context, final String expected) {
		String onServer = context.computeOnServer(server -> air(GameRuleValues.world(server), GameRuleValues.player(server)));
		String onClient = context.computeOnClient(client -> air(client.theWorld, client.thePlayer));
		LOGGER.info("A pig's air after a tick: {} on the server, {} on the client", onServer, onClient);
		check(onServer.equals(expected) && onClient.equals(expected), "a pig's air should be " + expected + " after a tick, was "
				+ onServer + " on the server and " + onClient + " on the client");
	}

	private static String air(final World world, final Entity player) {
		BlockPos pos = new BlockPos(player).up(20);
		return airAfterTick(world, pos, 100, Blocks.air.getDefaultState(), false) + " "
				+ airAfterTick(world, pos, 298, Blocks.air.getDefaultState(), false) + ", "
				+ airAfterTick(world, pos, 100, Blocks.water.getDefaultState(), false) + ", "
				+ airAfterTick(world, pos, 100, Blocks.water.getDefaultState(), true);
	}

	private static int airAfterTick(final World world, final BlockPos pos, final int before, final IBlockState around,
			final boolean waterBreathing) {
		EntityPig pig = new EntityPig(world);
		pig.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		pig.setAir(before);
		if (waterBreathing) {
			pig.addPotionEffect(new PotionEffect(Potion.waterBreathing.id, 100));
		}
		world.setBlockState(pos, around, 2);
		pig.onEntityUpdate();
		world.setBlockToAir(pos);
		return pig.getAir();
	}
}
