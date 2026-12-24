package com.urntt.version.advancement;

import net.minecraft.util.Vec3;

/** Where a player's fall, flight, or journey began. */
final class Travel {
	final Vec3 start;
	/** How long it has taken, in ticks. */
	final int duration;

	Travel(final Vec3 start, final int duration) {
		this.start = start;
		this.duration = duration;
	}
}
