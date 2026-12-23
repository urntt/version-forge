package com.urntt.version.client.camera;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;

/**
 * {@link Features#SNEAK_CAMERA}: how the camera follows the eye height of the entity it looks through. See
 * {@code docs/behavior.md}. Both ways are kept up to date in every tick, whatever the setting, so changing it never makes
 * the camera jump. The client has one camera, so there is one of this.
 */
public final class SneakCamera {
	/** 26.4.1 goes this part of what is left of the way each tick. */
	private static final float FOLLOWED_PER_TICK_26_4_1 = 0.5F;
	/** What 1.7.10 leaves of the way up each tick. */
	private static final float LEFT_PER_TICK_1_7_10 = 0.4F;

	private float previousNewer;
	private float newer;
	private Entity followed;
	private float previousOldest;
	private float oldest;

	/** Before the world's tick, which is where 26.4.1 moves its camera: it follows the eye height of the tick before. */
	public void beforeWorldTick(final Entity entity) {
		if (entity != null) {
			this.previousNewer = this.newer;
			this.newer += (entity.getEyeHeight() - this.newer) * FOLLOWED_PER_TICK_26_4_1;
		}
	}

	/** After the world's tick, in which 1.7.10 lowered the player at once and raised them step by step. */
	public void afterTick(final Minecraft minecraft) {
		Entity entity = minecraft.getRenderViewEntity();
		if (minecraft.theWorld == null || entity == null) {
			// Keeping the entity would keep the whole world it was in.
			this.followed = null;
			return;
		}
		if (minecraft.isGamePaused()) {
			return;
		}
		float height = entity.getEyeHeight();
		if (entity != this.followed) {
			this.followed = entity;
			this.oldest = height;
		}
		this.previousOldest = this.oldest;
		this.oldest = this.oldest > height ? height : height - (height - this.oldest) * LEFT_PER_TICK_1_7_10;
	}

	/** How high above the feet of {@code entity} the camera is, {@code partialTicks} after the last tick. */
	public float height(final Entity entity, final float partialTicks) {
		switch (VersionRules.client(Features.SNEAK_CAMERA)) {
			case V26_4_1:
				return between(this.previousNewer, this.newer, partialTicks);
			case V1_7_10:
				return entity == this.followed ? between(this.previousOldest, this.oldest, partialTicks) : entity.getEyeHeight();
			case V1_8_9:
			default:
				return entity.getEyeHeight();
		}
	}

	private static float between(final float from, final float to, final float part) {
		return from + (to - from) * part;
	}
}
