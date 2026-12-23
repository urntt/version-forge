package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;

/** Measures the features that change how the player moves. */
final class VersionMovementGameTest implements ClientGameTest {
	private static final double PRECISION = 1.0E-9;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		checkVelocityCutoff(context);
		context.leaveWorld();
	}

	/** 1.8.9 stops each axis below 0.005; 26.4.1 stops both horizontal axes while the speed along them is below 0.003. */
	private static void checkVelocityCutoff(final ClientGameTestContext context) {
		Settings.choose(context, Features.VELOCITY_CUTOFF, GameVersion.V1_8_9);
		JumpHeight.check(context, JumpHeight.IN_1_8_9, "in 1.8.9");
		checkSlide(context, 0.0049, 0.0, false);
		checkSlide(context, 0.0051, 0.0, true);

		Settings.choose(context, Features.VELOCITY_CUTOFF, GameVersion.V26_4_1);
		JumpHeight.check(context, JumpHeight.IN_26_4_1, "in 26.4.1");
		checkSlide(context, 0.0031, 0.0, true);
		// Together these are above the limit, and the next pair is below it.
		checkSlide(context, 0.0022, 0.0022, true);
		checkSlide(context, 0.0021, 0.0021, false);
		Settings.choose(context, Features.VELOCITY_CUTOFF, GameVersion.VANILLA);
	}

	/** Gives the standing player a small speed and checks whether it moves the player in the next tick. */
	private static void checkSlide(final ClientGameTestContext context, final double motionX, final double motionZ,
			final boolean moves) {
		double[] start = context.computeOnClient(client -> {
			client.thePlayer.motionX = motionX;
			client.thePlayer.motionZ = motionZ;
			return new double[] {client.thePlayer.posX, client.thePlayer.posZ};
		});
		context.waitTick();
		double[] end = context.computeOnClient(client -> new double[] {client.thePlayer.posX, client.thePlayer.posZ});
		double movedX = end[0] - start[0];
		double movedZ = end[1] - start[1];
		LOGGER.info("The speed ({}, {}) moved the player by ({}, {})", motionX, motionZ, movedX, movedZ);
		check(Math.abs(movedX - (moves ? motionX : 0.0)) < PRECISION && Math.abs(movedZ - (moves ? motionZ : 0.0)) < PRECISION,
				"the speed (" + motionX + ", " + motionZ + ") should " + (moves ? "move" : "not move") + " the player, but moved it by ("
						+ movedX + ", " + movedZ + ")");
	}
}
