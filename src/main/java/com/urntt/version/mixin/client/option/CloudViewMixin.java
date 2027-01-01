package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.sky.FarClouds;
import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Lets the camera see as far as the clouds of {@link NewerOption#CLOUD_DISTANCE} are. */
@Mixin(EntityRenderer.class)
public abstract class CloudViewMixin {
	@ModifyArg(method = "renderCloudsCheck", at = @At(value = "INVOKE", target = "Lorg/lwjgl/util/glu/Project;gluPerspective(FFFF)V", ordinal = 0, remap = false), index = 3)
	private float version$seeFarClouds(final float distance) {
		return Math.max(distance, FarClouds.distance());
	}
}
