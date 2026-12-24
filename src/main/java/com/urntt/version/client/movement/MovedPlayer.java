package com.urntt.version.client.movement;

/** What the mod remembers about the local player's last movement. */
public interface MovedPlayer {
	/** Called when the local player has moved by {@code x} and {@code z}, after collisions. */
	void version$moved(double x, double z);

	/** The block that holds the player up. */
	SupportingBlock version$supportingBlock();

	AutoJump version$autoJump();

	/** Whether the player ran into a wall that only turned them a little aside. */
	boolean version$onlyBrushesWall();
}
