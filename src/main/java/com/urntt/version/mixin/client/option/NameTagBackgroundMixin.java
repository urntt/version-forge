package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.TextBackground;
import net.minecraft.client.renderer.entity.Render;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Applies {@link com.urntt.version.client.option.NewerOption#TEXT_BACKGROUND_PLACE} to names in the world. */
@Mixin(Render.class)
public abstract class NameTagBackgroundMixin {
	@ModifyConstant(method = "renderLivingLabel", constant = @Constant(floatValue = 0.25F))
	private float version$background(final float vanilla) {
		return TextBackground.strength(vanilla);
	}
}
