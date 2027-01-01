package com.urntt.version.mixin.client.option;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.option.ChunkFade;
import net.minecraft.client.renderer.ChunkRenderContainer;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the {@link ChunkFade} which section is drawn next. */
@Mixin(ChunkRenderContainer.class)
public abstract class SectionsMixin {
	@Shadow
	private double viewEntityX;
	@Shadow
	private double viewEntityY;
	@Shadow
	private double viewEntityZ;

	@Inject(method = "preRenderChunk", at = @At("RETURN"))
	private void version$fade(final RenderChunk section, final CallbackInfo info) {
		BlockPos pos = section.getPosition();
		ClientProxy.chunkFade().startSection(section, pos.getX() - this.viewEntityX, pos.getY() - this.viewEntityY, pos.getZ() - this.viewEntityZ);
	}
}
