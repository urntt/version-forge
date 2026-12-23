package com.urntt.version.gametest.mixin;

import com.urntt.version.gametest.DrawnVertices;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells {@link DrawnVertices} what is drawn. */
@Mixin(Tessellator.class)
public abstract class TessellatorMixin {
	@Shadow
	private WorldRenderer worldRenderer;

	@Inject(method = "draw", at = @At("HEAD"))
	private void version$record(final CallbackInfo info) {
		DrawnVertices.record(this.worldRenderer);
	}
}
