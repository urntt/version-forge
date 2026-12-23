package com.urntt.version.mixin.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.projectile.EntityArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** {@link Features#ARROW_WATER}. */
@Mixin(EntityArrow.class)
public abstract class ArrowMixin {
	/** What an arrow of 1.7.10 keeps of its speed in each tick in water. */
	@Unique
	private static final float version$OLDER_DRAG = 0.8F;

	@ModifyConstant(method = "onUpdate", constant = @Constant(floatValue = 0.6F))
	private float version$dragInWater(final float vanilla) {
		return VersionRules.version(Features.ARROW_WATER, (EntityArrow) (Object) this) == GameVersion.V1_7_10
				? version$OLDER_DRAG : vanilla;
	}
}
