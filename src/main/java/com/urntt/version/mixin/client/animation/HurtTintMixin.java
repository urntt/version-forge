package com.urntt.version.mixin.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** {@link Features#HURT_TINT}: how red hurt and dying mobs and players turn. */
@Mixin(RendererLivingEntity.class)
public abstract class HurtTintMixin {
	@Unique
	private static final float OLDER_RED = 0.4F;

	@ModifyConstant(method = "setBrightness", constant = @Constant(floatValue = 0.3F))
	private float version$red(final float vanilla) {
		return VersionRules.client(Features.HURT_TINT) == GameVersion.V1_7_10 ? OLDER_RED : vanilla;
	}
}
