package com.urntt.version.client.movement;

/** What the mod remembers about the keyboard's movement input. */
public interface SneakingInput {
	/** Whether sneaking slowed the input when the keys were last read. */
	boolean version$isSlowedBySneaking();
}
