package com.urntt.version.client.camera;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.client.camera.LookAccessor;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;

/**
 * {@link Features#TARGET_LAG}: the direction in which the game looks for the block and the entity the player aims at.
 * Vanilla takes the yaw of the head, which the player only turns to their own once per tick, so it is behind the camera's;
 * 26.4.1 takes the camera's ({@code LocalPlayer.getViewYRot}).
 */
public final class CameraLook {
	private CameraLook() {
	}

	public static Vec3 of(final Entity entity, final float partialTicks) {
		if (!(entity instanceof EntityPlayerSP) || VersionRules.client(Features.TARGET_LAG) != GameVersion.V26_4_1) {
			return entity.getLook(partialTicks);
		}
		return ((LookAccessor) entity).version$directionOf(between(entity.prevRotationPitch, entity.rotationPitch, partialTicks),
				between(entity.prevRotationYaw, entity.rotationYaw, partialTicks));
	}

	private static float between(final float from, final float to, final float part) {
		return from + (to - from) * part;
	}
}
