package com.urntt.version.client.camera;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.EntityLivingBase;

/**
 * {@link Features#HURT_TILT}: where the hit that hurt the player came from. 1.8.9's server works it out but never tells the
 * client, which always tilts the same way. A server with the mod, the integrated one too, tells it.
 */
public final class HurtTilt {
	/** Set on a network thread. */
	private volatile float direction;

	/** Forgets the server. */
	public void reset() {
		this.direction = 0.0F;
	}

	/** The server told where a hit on the player came from, in degrees from where they looked. */
	public void onHurt(final float from) {
		this.direction = from;
	}

	/** The direction the camera of {@code entity}, whose eyes the player sees through, tilts to. */
	public float direction(final EntityLivingBase entity) {
		return entity instanceof EntityPlayerSP && VersionRules.client(Features.HURT_TILT) == GameVersion.V26_4_1 ? this.direction
				: entity.attackedAtYaw;
	}
}
