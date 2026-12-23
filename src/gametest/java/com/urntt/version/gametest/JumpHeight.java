package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;

/** Measures the highest jump, which depends on when a small vertical speed counts as zero. */
final class JumpHeight {
	/** In 1.8.9, where the vertical speed becomes 0 below 0.005 blocks per tick. */
	static final double IN_1_8_9 = 1.24919;
	/** In 26.4.1, where it becomes 0 below 0.003 blocks per tick. */
	static final double IN_26_4_1 = 1.25220;
	private static final double PRECISION = 1.0E-5;
	/** Longer than a jump, which takes 12 ticks. */
	private static final int JUMP_TICKS = 20;

	private JumpHeight() {
	}

	/** Lets the player jump once and checks the height; {@code situation} completes "the highest jump ...". */
	static void check(final ClientGameTestContext context, final double expected, final String situation) {
		double ground = context.computeOnClient(client -> client.thePlayer.posY);
		double highest = ground;
		context.holdKey(settings -> settings.keyBindJump);
		for (int tick = 0; tick < JUMP_TICKS; tick++) {
			context.waitTick();
			context.releaseKey(settings -> settings.keyBindJump);
			highest = Math.max(highest, context.computeOnClient(client -> client.thePlayer.posY));
		}
		double height = highest - ground;
		LOGGER.info("Highest jump {}: {} blocks", situation, height);
		ClientGameTestContext.check(Math.abs(height - expected) < PRECISION, "the highest jump " + situation + " should be "
				+ expected + " blocks, but was " + height);
	}
}
