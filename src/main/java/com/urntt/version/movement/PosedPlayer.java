package com.urntt.version.movement;

/** A player with the pose that {@code mixin.movement.PlayerPoseMixin} works out, on both sides. */
public interface PosedPlayer {
	/** The pose at the end of the last tick. */
	PlayerPose version$pose();

	/** Whether the player swims, which also changes how they move. */
	boolean version$isSwimming();

	/** Whether the player is in the pose of swimming without water, because nothing higher fits. */
	boolean version$isCrawling();

	/** Whether the lack of room above makes the player crouch without the sneak key. */
	boolean version$isKeptFromStanding();

	/** Whether a crouching player would fit where the player is. */
	boolean version$canCrouch();

	/** Whether the player's eyes were in water at the start of this tick. */
	boolean version$areEyesInWater();

	/** The same a tick earlier, which is when 26.4.1 looks for what stops a sprint. */
	boolean version$wereEyesInWater();

	/** Decides whether the player swims, once their contact with water in this tick is known. */
	void version$updateSwimming();

	/** How far the player's body has turned into the pose of swimming, from 0 to 1. */
	float version$swimAmount(float partialTicks);
}
