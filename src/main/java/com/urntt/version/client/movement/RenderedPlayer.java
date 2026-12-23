package com.urntt.version.client.movement;

import com.urntt.version.movement.PlayerPose;
import com.urntt.version.movement.PosedPlayer;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.entity.Entity;

/**
 * The player who is being drawn. Vanilla's model and its layers ask whether the player sneaks to bend and lower them. While a
 * player is drawn, the answer follows their pose: a swimming player who holds the sneak key does not bend, and one without
 * room to stand does without it.
 */
public final class RenderedPlayer {
	private static AbstractClientPlayer player;

	private RenderedPlayer() {
	}

	/** Called before a player is drawn. */
	public static void start(final AbstractClientPlayer drawn) {
		player = drawn;
	}

	/** Called once the player is drawn. */
	public static void end() {
		player = null;
	}

	/** Whether {@code entity} should look like someone who sneaks, where {@code sneaking} is whether they do. */
	public static boolean looksSneaking(final Entity entity, final boolean sneaking) {
		if (entity != player || entity == null) {
			return sneaking;
		}
		PlayerPose pose = ((PosedPlayer) entity).version$pose();
		return pose == PlayerPose.CROUCHING || sneaking && pose != PlayerPose.SWIMMING;
	}
}
