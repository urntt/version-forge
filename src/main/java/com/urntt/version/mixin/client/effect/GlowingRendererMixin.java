package com.urntt.version.mixin.client.effect;

import com.urntt.version.client.effect.Outlines;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Mobs and players draw all of themselves for {@link Outlines}, where vanilla's outlines only have the body. */
@Mixin(RenderManager.class)
public abstract class GlowingRendererMixin {
	@Redirect(method = "doRenderEntity", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/entity/RendererLivingEntity;setRenderOutlines(Z)V"))
	private void version$drawAll(final RendererLivingEntity<?> renderer, final boolean outlines) {
		renderer.setRenderOutlines(outlines && !Outlines.areDrawing());
	}
}
