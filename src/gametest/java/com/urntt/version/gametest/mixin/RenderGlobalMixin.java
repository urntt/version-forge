package com.urntt.version.gametest.mixin;

import com.urntt.version.gametest.DrawnOutline;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.util.AxisAlignedBB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records the boxes that vanilla draws, see {@link DrawnOutline}. */
@Mixin(RenderGlobal.class)
public abstract class RenderGlobalMixin {
	@Inject(method = "drawSelectionBoundingBox(Lnet/minecraft/util/AxisAlignedBB;)V", at = @At("HEAD"))
	private static void version$record(final AxisAlignedBB box, final CallbackInfo info) {
		DrawnOutline.recordBox();
	}
}
