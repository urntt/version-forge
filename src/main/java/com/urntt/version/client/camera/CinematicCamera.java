package com.urntt.version.client.camera;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.MouseHelper;

/**
 * {@link Features#CINEMATIC_CAMERA}: 26.4.1 smooths the mouse's movement in every frame, by the frame's time
 * ({@code MouseHandler.turnPlayer}), so the view starts to turn in the frame of the movement. Vanilla does it once per
 * tick and spreads the result over the next one.
 */
public final class CinematicCamera {
	private static final double NANOS_PER_SECOND = 1.0E9;

	private final SmoothTurn yaw = new SmoothTurn();
	private final SmoothTurn pitch = new SmoothTurn();
	private long lastFrame;
	private double frameSeconds;

	/** At the start of each frame, whether or not the mouse turns the player in it. */
	public void startFrame(final GameSettings settings, final long nanoTime) {
		this.frameSeconds = (nanoTime - this.lastFrame) / NANOS_PER_SECOND;
		this.lastFrame = nanoTime;
		if (!settings.smoothCamera) {
			this.yaw.clear();
			this.pitch.clear();
		}
	}

	/** Turns the player for this frame. Returns whether it did, which it leaves to vanilla in 1.8.9. */
	public boolean turn(final Minecraft minecraft, final EntityPlayerSP player) {
		if (VersionRules.client(Features.CINEMATIC_CAMERA) != GameVersion.V26_4_1) {
			return false;
		}
		GameSettings settings = minecraft.gameSettings;
		MouseHelper mouse = minecraft.mouseHelper;
		double base = settings.mouseSensitivity * 0.6F + 0.2F;
		double sensitivity = base * base * base * 8.0;
		double share = this.frameSeconds * sensitivity;
		double yawTurn = this.yaw.next(MouseTurn.sideways(mouse) * sensitivity, share);
		double pitchTurn = this.pitch.next(mouse.deltaY * sensitivity, share);
		player.setAngles((float) yawTurn, (float) (settings.invertMouse ? -pitchTurn : pitchTurn));
		return true;
	}
}
