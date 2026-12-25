package com.urntt.version.mixin.client.water;

import net.minecraft.client.renderer.chunk.CompiledChunk;
import net.minecraft.util.EnumWorldBlockLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Says that something is drawn in a layer of a chunk. */
@Mixin(CompiledChunk.class)
public interface CompiledChunkInvoker {
	@Invoker("setLayerUsed")
	void version$setLayerUsed(EnumWorldBlockLayer layer);
}
