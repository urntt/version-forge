package com.urntt.version.mixin.client.camera;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import net.minecraft.client.renderer.ItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** {@link Features#WATER_OVERLAY}: how opaque the picture of water in front of the camera is. */
@Mixin(ItemRenderer.class)
public abstract class WaterOverlayMixin {
	private static final float NEWER_OPACITY = 0.1F;

	@ModifyConstant(method = "renderWaterOverlayTexture", constant = @Constant(floatValue = 0.5F))
	private float version$fadeWater(final float opacity) {
		return ClientProxy.controller().draws(Features.WATER_OVERLAY) ? NEWER_OPACITY : opacity;
	}
}
