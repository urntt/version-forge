package com.urntt.version.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.client.hand.Hands;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;

/** {@link Features#ROD_LINE}: where a fishing line starts. */
public final class FishingLine {
	/** 1.7.10's point in first person: to the left of the eyes, up, and ahead, before the head turns it. */
	private static final Vec3 OLDER_POINT = new Vec3(-0.5, 0.03, 0.8);
	/** Where the newer game shows the tip of the rod, in halves of the window from its middle. */
	private static final double TIP_RIGHT = 0.525;
	private static final double TIP_DOWN = 0.1;
	/** How far away that point is before it is scaled with the field of view. */
	private static final double NEAR = 0.05;
	private static final double FIELD_OF_VIEW_SCALE = 960.0;
	/** How far ahead of the body 1.7.10's line started in third person. */
	private static final double OLDER_AHEAD = 0.85;

	private FishingLine() {
	}

	/** Whether the rod of {@code angler} is on their left. */
	public static boolean isLeft(final EntityPlayer angler) {
		return Hands.fishesWithOffhand(angler) != Hands.isLeftHanded(angler);
	}

	/** The point in first person, instead of {@code vanilla}, before it is turned with the head and swung with the arm. */
	public static Vec3 start(final Vec3 vanilla, final EntityPlayer angler) {
		Vec3 right = start(vanilla);
		return isLeft(angler) ? new Vec3(-right.xCoord, right.yCoord, right.zCoord) : right;
	}

	private static Vec3 start(final Vec3 vanilla) {
		GameVersion version = VersionRules.client(Features.ROD_LINE);
		if (version == GameVersion.V1_7_10) {
			return OLDER_POINT;
		}
		if (version != GameVersion.V26_4_1) {
			return vanilla;
		}
		Minecraft client = Minecraft.getMinecraft();
		double fieldOfView = client.gameSettings.fovSetting;
		double halfHeight = Math.tan(Math.toRadians(fieldOfView) / 2.0) * NEAR;
		double halfWidth = halfHeight * client.displayWidth / client.displayHeight;
		double scale = FIELD_OF_VIEW_SCALE / fieldOfView;
		return new Vec3(-TIP_RIGHT * halfWidth * scale, -TIP_DOWN * halfHeight * scale, NEAR * scale);
	}

	/** How far ahead of the body the line starts in third person. */
	public static double ahead(final double vanilla) {
		return isOlder() ? OLDER_AHEAD : vanilla;
	}

	/** How far it moves down with a sneaking player. */
	public static double sneakingDrop(final double vanilla) {
		return isOlder() ? 0.0 : vanilla;
	}

	private static boolean isOlder() {
		return VersionRules.client(Features.ROD_LINE) == GameVersion.V1_7_10;
	}
}
