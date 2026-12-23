package com.urntt.version.mixin.client.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.entity.EntityPlayerSP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * {@link Features#POSITION_PACKETS}: vanilla sends the position once the player has moved more than 0.03 blocks since the last
 * one, and every 21st tick; 26.4.1 after 0.0002 blocks, and every 20th tick ({@code LocalPlayer.sendPosition}).
 */
@Mixin(EntityPlayerSP.class)
public abstract class PositionPacketsMixin {
	private static final double DISTANCE_SQUARED_26_4_1 = 2.0E-4 * 2.0E-4;
	/** Vanilla compares the ticks since the last position before it counts the current one. */
	private static final int TICKS_BEFORE_26_4_1 = 19;

	@ModifyConstant(method = "onUpdateWalkingPlayer", constant = @Constant(doubleValue = 9.0E-4))
	private double version$distance(final double squared) {
		return version$isNewer() ? DISTANCE_SQUARED_26_4_1 : squared;
	}

	@ModifyConstant(method = "onUpdateWalkingPlayer", constant = @Constant(intValue = 20))
	private int version$ticks(final int ticks) {
		return version$isNewer() ? TICKS_BEFORE_26_4_1 : ticks;
	}

	@Unique
	private static boolean version$isNewer() {
		return VersionRules.client(Features.POSITION_PACKETS) == GameVersion.V26_4_1;
	}
}
