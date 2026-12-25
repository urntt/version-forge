package com.urntt.version.mixin.client.water;

import com.urntt.version.client.water.WaterView;
import com.urntt.version.water.Waterlogging;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.chunk.ChunkCompileTaskGenerator;
import net.minecraft.client.renderer.chunk.CompiledChunk;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.World;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Waterlogging}: draws the water in blocks before a part of a chunk is drawn, into the layer for water. */
@Mixin(RenderChunk.class)
public abstract class DrawnWaterMixin {
	@Shadow
	private World world;

	@Shadow
	public abstract BlockPos getPosition();

	@Shadow
	protected abstract void preRenderBlocks(WorldRenderer renderer, BlockPos pos);

	@Inject(method = "rebuildChunk", at = @At(value = "FIELD", opcode = Opcodes.PUTSTATIC,
			target = "Lnet/minecraft/client/renderer/chunk/RenderChunk;renderChunksUpdated:I"))
	private void version$drawWater(final float x, final float y, final float z, final ChunkCompileTaskGenerator task, final CallbackInfo info) {
		List<BlockPos> places = WaterView.inSection(this.world, this.getPosition());
		if (places.isEmpty()) {
			return;
		}
		CompiledChunk chunk = task.getCompiledChunk();
		WorldRenderer renderer = task.getRegionRenderCacheBuilder().getWorldRendererByLayer(EnumWorldBlockLayer.TRANSLUCENT);
		if (!chunk.isLayerStarted(EnumWorldBlockLayer.TRANSLUCENT)) {
			chunk.setLayerStarted(EnumWorldBlockLayer.TRANSLUCENT);
			this.preRenderBlocks(renderer, this.getPosition());
		}
		WaterView view = new WaterView(this.world, new ChunkCache(this.world, this.getPosition().add(-1, -1, -1), this.getPosition().add(16, 16, 16), 1));
		for (BlockPos pos : places) {
			if (Minecraft.getMinecraft().getBlockRendererDispatcher().renderBlock(Blocks.water.getDefaultState(), pos, view, renderer)) {
				((CompiledChunkInvoker) chunk).version$setLayerUsed(EnumWorldBlockLayer.TRANSLUCENT);
			}
		}
	}
}
