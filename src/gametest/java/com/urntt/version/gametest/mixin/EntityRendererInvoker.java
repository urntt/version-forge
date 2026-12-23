package com.urntt.version.gametest.mixin;

import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The steps that place and turn the camera, which change OpenGL's current matrix. */
@Mixin(EntityRenderer.class)
public interface EntityRendererInvoker {
	@Invoker("orientCamera")
	void version$orientCamera(float partialTicks);

	@Invoker("setupViewBobbing")
	void version$setupViewBobbing(float partialTicks);

	@Invoker("hurtCameraEffect")
	void version$hurtCameraEffect(float partialTicks);
}
