package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.TextBackground;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Applies {@link com.urntt.version.client.option.NewerOption#TEXT_BACKGROUND_PLACE} to the names of those who sneak. */
@Mixin(RendererLivingEntity.class)
public abstract class SneakingNameBackgroundMixin {
	@ModifyConstant(method = "renderName", constant = @Constant(floatValue = 0.25F))
	private float version$background(final float vanilla) {
		return TextBackground.strength(vanilla);
	}
}
