package com.urntt.version.client.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

/** What the player aims at ({@code EntityRenderer.getMouseOver}), in the versions the player chose. See {@code docs/behavior.md}. */
public final class TargetReach {
	/** The reach for entities in creative mode in 26.4.1, the same as for blocks: 3 plus 2. */
	private static final double CREATIVE = 5.0;
	/** What vanilla adds to every side of most entities. */
	private static final float MARGIN = 0.1F;

	private TargetReach() {
	}

	/** How much larger than itself {@code entity} is to aim at. 26.4.1 only kept what fireballs have. */
	public static float margin(final Entity entity) {
		float margin = entity.getCollisionBorderSize();
		return margin == MARGIN && VersionRules.client(Features.TARGET_MARGIN) == GameVersion.V26_4_1 ? 0.0F : margin;
	}

	/** How far to look for entities in creative mode at most. */
	public static double creative(final double vanilla) {
		return VersionRules.client(Features.CREATIVE_REACH) == GameVersion.V26_4_1 ? CREATIVE : vanilla;
	}

	/**
	 * How far away an entity may be so that {@code block} does not hide it. Vanilla also takes the last block of air that the
	 * player looks into for one that hides what is behind its near side.
	 */
	public static double toBlock(final MovingObjectPosition block, final Vec3 eyes, final boolean isCreative) {
		if (isCreative && block.typeOfHit == MovingObjectPosition.MovingObjectType.MISS
				&& VersionRules.client(Features.CREATIVE_REACH) == GameVersion.V26_4_1) {
			return CREATIVE;
		}
		return block.hitVec.distanceTo(eyes);
	}
}
