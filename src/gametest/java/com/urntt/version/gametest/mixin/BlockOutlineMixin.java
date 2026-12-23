package com.urntt.version.gametest.mixin;

import com.urntt.version.block.BlockShape;
import com.urntt.version.client.block.BlockOutline;
import com.urntt.version.gametest.DrawnOutline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records the outlines that the mod draws, see {@link DrawnOutline}. */
@Mixin(value = BlockOutline.class, remap = false)
public abstract class BlockOutlineMixin {
	@Inject(method = "draw", at = @At("HEAD"))
	private static void version$record(final BlockShape shape, final double x, final double y, final double z, final CallbackInfo info) {
		DrawnOutline.record(shape);
	}
}
