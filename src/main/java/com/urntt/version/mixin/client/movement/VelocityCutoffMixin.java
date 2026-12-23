package com.urntt.version.mixin.client.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * {@link Features#VELOCITY_CUTOFF}, for the local player. Vanilla sets each axis of the velocity to 0 while it is below
 * 0.005 ({@code EntityLivingBase.onLivingUpdate}). 26.4.1 sets a player's horizontal velocity to 0 while its length is
 * below 0.003, and the vertical one while that is below 0.003 ({@code LivingEntity.aiStep}).
 */
@Mixin(EntityLivingBase.class)
public abstract class VelocityCutoffMixin {
	private static final double CUTOFF_26_4_1 = 0.003;
	private static final double NEVER = 0.0;
	private static final double ALWAYS = Double.POSITIVE_INFINITY;

	/** The x axis, and the z axis after it: both or neither count as zero, so the second one finds the same answer. */
	@ModifyConstant(method = "onLivingUpdate", constant = {
			@Constant(doubleValue = 0.005, ordinal = 0), @Constant(doubleValue = 0.005, ordinal = 2)})
	private double version$horizontalCutoff(final double cutoff) {
		if (!this.version$isNewer()) {
			return cutoff;
		}
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		return self.motionX * self.motionX + self.motionZ * self.motionZ < CUTOFF_26_4_1 * CUTOFF_26_4_1 ? ALWAYS : NEVER;
	}

	@ModifyConstant(method = "onLivingUpdate", constant = @Constant(doubleValue = 0.005, ordinal = 1))
	private double version$verticalCutoff(final double cutoff) {
		return this.version$isNewer() ? CUTOFF_26_4_1 : cutoff;
	}

	@Unique
	private boolean version$isNewer() {
		return (Object) this instanceof EntityPlayerSP
				&& VersionRules.client(Features.VELOCITY_CUTOFF) == GameVersion.V26_4_1;
	}
}
