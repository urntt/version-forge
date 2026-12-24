package com.urntt.version.mixin.client.camera;

import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(EntityRenderer.class)
public interface FovInvoker {
	/** The vertical field of view of the camera, in degrees. */
	@Invoker("getFOVModifier")
	float version$getFov(float partialTicks, boolean usesSetting);
}
